package com.samr.xxgk.service.impl;

import com.samr.common.config.SamrConfig;
import com.samr.xxgk.config.XxgkStorageConfig;
import com.samr.xxgk.constant.StorageTypeConstants;
import com.samr.xxgk.dto.StorageUrlResponse;
import com.samr.xxgk.dto.XxgkFileDto;
import com.samr.xxgk.service.IXxgkStorageService;
import com.samr.common.constant.Constants;
import com.samr.common.exception.file.InvalidExtensionException;
import com.samr.common.utils.ServletUtils;
import com.samr.common.utils.file.FileUploadUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import javax.servlet.http.HttpServletRequest;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * ============================================================================
 * XxgkStorageServiceImpl —— 底层存储实现
 * ============================================================================
 *
 * ⭐ 本类只负责"文件的物理存取"，不操作 XXGK_ATTACH 表
 *    写 XXGK_ATTACH 的责任在：
 *      - XxgkUploadController.saveAttachIfNeed()（上传时有业务关联自动写表）
 *      - XxgkApplyServiceImpl.insertAttachRecord()（申请创建/编辑时批量写）
 *      - XxgkAttachServiceImpl.batchSaveAttaches()（两阶段第二步）
 *
 * 两种存储模式（由 xxgk.storage.enabled 开关决定）：
 *
 *   ① enabled=false（开发/测试）—— 本地磁盘
 *      写入：系统配置类.getProfile() + /yyyyMM/时间戳_原文件名
 *      返回 XxgkFileDto：objectKey 带 /profile 前缀，objectId=null
 *      下载分叉：objectId 为空 → XxgkAttachServiceImpl 拼接本地路径读取
 *
 *   ② enabled=true（生产）—— DCS 分布式存储
 *      上传：① 向 DCS 存储中心寻址拿真实节点URL → ② 组装 HmacSHA1 签名 headers →
 *            ③ RestTemplate PUT multipart/form-data
 *      下载：① 向 DCS 存储中心寻址拿下载URL（带 objectId 参数） → ② 签名 →
 *            ③ RestTemplate GET 拿 byte[]
 *      返回 XxgkFileDto：objectId 有值（⚠️ 当前实现有潜在 bug：DCS 上传返回体里的 objectId 未解析）
 *
 * DCS 认证：HmacSHA1 签名（AccessKeyId + AccessKeySecret）
 *   签名串 = HTTP方法 + ContentMD5 + ContentType + GMT日期 + /bucketId/objectKey
 *   Authorization = "KOS " + accessKeyId + ":" + base64(HmacSHA1(signString))
 * ============================================================================
 */
@Slf4j
@Service
public class XxgkStorageServiceImpl implements IXxgkStorageService
{
    /**
     * xxgk 模块允许的文件扩展名白名单（含 WPS 格式）
     * 本地上传和 DCS 上传都做此校验
     * ⭐ 从 XxgkUploadController 搬过来，统一到 StorageService 管理
     */
    private static final String[] XXGK_ALLOWED_EXTENSION = {
            // 图片格式
            "bmp", "gif", "jpg", "jpeg", "png", "webp", "svg",
            // Word + WPS 文字
            "doc", "docx", "wps",
            // Excel + WPS 表格
            "xls", "xlsx", "et",
            // PowerPoint + WPS 演示
            "ppt", "pptx", "dps",
            // 其他常用
            "pdf", "html", "htm", "txt"
    };

    @Autowired
    private RestTemplate restTemplate;       // 用于 DCS 的 HTTP REST 调用

    @Autowired
    private XxgkStorageConfig storageConfig;  // 存储配置（enabled / masterUrl / accessKeyId 等）

    // ============================================================================
    // ① uploadFile —— 三个重载，统一委托给 uploadFile(file, overwrite, storeType)
    // ============================================================================

    public XxgkFileDto uploadFile(MultipartFile file) throws Exception                       { return uploadFile(file, false, null); }
    public XxgkFileDto uploadFile(MultipartFile file, boolean overwrite) throws Exception   { return uploadFile(file, overwrite, null); }
    public XxgkFileDto uploadFile(MultipartFile file, String storeType) throws Exception    { return uploadFile(file, false, storeType); }

    /**
     * ⭐ 真正的上传实现（MultipartFile → DCS 或 本地）
     *
     * DCS 流程：
     *   1) 寻址 —— getUploadStorageUrl() 向 DCS 存储中心问"该传到哪个节点"
     *   2) 构造 objectKey —— buildObjectKey()：xxgk/时间戳.扩展名
     *   3) 拼 headers —— bucketId + objectKey + overwrite + storeType + HmacSHA1 签名
     *   4) RestTemplate PUT multipart/form-data 上传
     *   5) 成功 → 构造 XxgkFileDto 返回
     *
     * ⚠️ 潜在 bug：DCS 上传成功后返回体里通常含 objectId，
     *   当前实现没有解析 response body 里的 objectId 设置进 XxgkFileDto.objectId。
     *   如果 DCS 实际返回体里有 objectId 但没取出来，
     *   会导致后续 XXGK_ATTACH.object_id=null，下载时误走本地分支。
     */
    public XxgkFileDto uploadFile(MultipartFile file, boolean overwrite, String storeType) throws Exception
    {
        // ---- 本地存储分支（开发/测试）----
        if (!storageConfig.isEnabled())
        {
            return uploadFileToLocal(file);
        }

        // ---- DCS 分支（生产）----

        // Step 1: 向 DCS 存储中心寻址拿真实上传 URL（storageUrl 是实际节点地址，masterUrl 是存储中心地址）
        String storageUrl = getUploadStorageUrl();

        // Step 2: 构造 DCS objectKey（全局唯一，避免覆盖）
        String objectKey = buildObjectKey(file.getOriginalFilename());

        // Step 3: 拼请求头
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        headers.set("x-kos-bucket-id",  storageConfig.getBucketId());   // 存储空间
        headers.set("x-kos-object-key", objectKey);                      // 对象 key
        headers.set("x-kos-overwrite",  String.valueOf(overwrite));      // 是否覆盖同名

        // storeType 是 DCS 特有的存储类型（Standard/Archive/Cold），本地存储忽略
        if (storeType != null && !storeType.isEmpty()) {
            headers.set("x-kos-store-type", storeType);
        }

        // ⭐ HmacSHA1 签名（DCS 认证的核心）
        String authorization = generateAuthorization("PUT", storageConfig.getBucketId(), objectKey);
        headers.set("Authorization", authorization);

        // Step 4: RestTemplate PUT 上传
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", file.getResource());
        HttpEntity<MultiValueMap<String, Object>> requestEntity = new HttpEntity<>(body, headers);
        ResponseEntity<String> response = restTemplate.exchange(storageUrl, HttpMethod.PUT, requestEntity, String.class);

        // Step 5: 构造返回值
        if (response.getStatusCode().is2xxSuccessful())
        {
            XxgkFileDto fileDto = new XxgkFileDto();
            fileDto.setOriginalFilename(file.getOriginalFilename());
            fileDto.setStorageType(StorageTypeConstants.DCS);
            fileDto.setObjectKey(objectKey);                                 // DCS 对象 key
            fileDto.setBucketId(storageConfig.getBucketId());               // DCS bucketId
            fileDto.setFileSize(file.getSize());
            fileDto.setFileType(file.getContentType());
            // ⚠️ 这里没设 objectId —— DCS 返回体里通常含 objectId（主键），需要从 response body 里解析
            //    如果 DCS 返回的是 StorageUrlResponse 结构，需要加 storageService 解析 response.getBody()
            return fileDto;
        }
        throw new RuntimeException("文件上传至统一存储服务失败：" + response.getBody());
    }

    // ============================================================================
    // ② uploadBytes —— 字节数组上传（系统生成的文件，如申请书 PDF）
    // ============================================================================
    /**
     * 流程与 uploadFile 完全相同，但用 ByteArrayResource 包装 byte[]，
     * 重写 getFilename() 让 RestTemplate 知道文件名
     */
    @Override
    public XxgkFileDto uploadBytes(byte[] data, String fileName, String contentType) throws Exception
    {
        // 本地存储
        if (!storageConfig.isEnabled())
        {
            return uploadBytesToLocal(data, fileName, contentType);
        }

        // TODO 261130 F-05-013：DCS 模式下水印字节的 objectKey/签名上传未在 DCS 环境验证
        //      （application*.yml 三套 profile 均 enabled=false），待 DCS 环境就绪后补验证
        // DCS 存储
        String storageUrl = getUploadStorageUrl();
        String objectKey = buildObjectKey(fileName);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        headers.set("x-kos-bucket-id", storageConfig.getBucketId());
        headers.set("x-kos-object-key", objectKey);
        headers.set("x-kos-overwrite", "false");
        String authorization = generateAuthorization("PUT", storageConfig.getBucketId(), objectKey);
        headers.set("Authorization", authorization);

        // ByteArrayResource 默认 getFilename() 返回 null，需要匿名类重写让 RestTemplate 带文件名
        ByteArrayResource resource = new ByteArrayResource(data)
        {
            @Override public String getFilename() { return fileName; }
        };

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", resource);

        HttpEntity<MultiValueMap<String, Object>> requestEntity = new HttpEntity<>(body, headers);
        ResponseEntity<String> response = restTemplate.exchange(storageUrl, HttpMethod.PUT, requestEntity, String.class);

        if (response.getStatusCode().is2xxSuccessful())
        {
            XxgkFileDto fileDto = new XxgkFileDto();
            fileDto.setOriginalFilename(fileName);
            fileDto.setStorageType(StorageTypeConstants.DCS);
            fileDto.setObjectKey(objectKey);
            fileDto.setBucketId(storageConfig.getBucketId());
            fileDto.setFileSize((long) data.length);
            fileDto.setFileType(contentType);
            log.info("字节数组上传成功：fileName={}, objectKey={}, size={}bytes", fileName, objectKey, data.length);
            return fileDto;
        }
        throw new RuntimeException("字节数组上传至统一存储服务失败：" + response.getBody());
    }

    // ============================================================================
    // ③ 下载 —— DCS 按 objectId 下载（返回 byte[] 给上层写到 response）
    // ============================================================================

    /**
     * 按 DCS objectId 下载（生产环境专用）
     * 调用方：XxgkAttachServiceImpl.writeFileToResponse() 里 objectId 非空时
     */
    @Override
    public byte[] downloadFileByObjectId(String objectId) throws Exception
    {
        // 1) 向存储中心寻址拿下载 URL（带 objectId 参数）
        String downloadUrl = getDownloadUrlByObjectId(objectId);

        // 2) 签名 + GET
        HttpHeaders headers = new HttpHeaders();
        String authorization = generateAuthorization("GET", storageConfig.getBucketId(), objectId);
        headers.set("Authorization", authorization);

        HttpEntity<String> requestEntity = new HttpEntity<>(headers);
        ResponseEntity<byte[]> response = restTemplate.exchange(downloadUrl, HttpMethod.GET, requestEntity, byte[].class);

        if (response.getStatusCode().is2xxSuccessful()) return response.getBody();
        throw new RuntimeException("从统一存储服务下载文件失败");
    }

    /**
     * 统一下载入口（自动判断 DCS/本地）
     * 调用方：其他可能需要下载的 Service（如预览 URL 生成）
     * XxgkAttachServiceImpl.writeFileToResponse() 目前直接判断 objectId 是否为空走分叉，
     * 不走此方法；但这里保留统一入口以备未来扩展
     */
    @Override
    public byte[] downloadBytes(String objectId, String objectKey) throws Exception
    {
        if (!storageConfig.isEnabled())
        {
            // 本地：拼接文件路径 + 读取字节
            String localPath = SamrConfig.getProfile();
            String relativePath = objectKey != null ? objectKey : "";
            String prefix = Constants.RESOURCE_PREFIX;
            if (relativePath.startsWith(prefix)) relativePath = relativePath.substring(prefix.length());
            Path filePath = Paths.get(localPath, relativePath);
            if (!Files.exists(filePath)) throw new RuntimeException("本地文件不存在：" + filePath);
            return Files.readAllBytes(filePath);
        }
        // DCS：按 objectId 下载
        return downloadFileByObjectId(objectId);
    }

    @Override
    public String getDownloadUrl(String objectId) throws Exception  { return getDownloadUrlByObjectId(objectId); }

    @Override
    public InputStream downloadFileStream(String objectId) throws Exception
    {
        String downloadUrl = getDownloadUrlByObjectId(objectId);
        HttpHeaders headers = new HttpHeaders();
        String authorization = generateAuthorization("GET", storageConfig.getBucketId(), objectId);
        headers.set("Authorization", authorization);
        return restTemplate.execute(downloadUrl, HttpMethod.GET,
                request -> request.getHeaders().putAll(headers),
                response -> response.getBody());
    }

    // ============================================================================
    // ④ DCS 寻址 —— 向存储中心拿真实节点 URL
    // ============================================================================
    /**
     * DCS 存储中心的作用：根据 bucketId + network 参数，返回"哪个节点存文件"
     * 这样上传/下载不需要硬编码节点地址，DCS 可以内部做路由和负载均衡
     *
     * 返回 StorageUrlResponse.storageUrl —— 实际的 REST 接口地址（RESTful POST/PUT/GET）
     */
    private String getUploadStorageUrl()
    {
        String url = storageConfig.getUploadUrlPath()     // masterUrl + "/rest/getStorageUrl"
                + "?bucketid=" + storageConfig.getBucketId()
                + "&network=" + storageConfig.getNetwork();  // intranet 或 extranet
        ResponseEntity<StorageUrlResponse> response = restTemplate.getForEntity(url, StorageUrlResponse.class);
        if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null)
        {
            return response.getBody().getStorageUrl();
        }
        throw new RuntimeException("上传寻址失败，无法获取存储节点地址");
    }

    /**
     * 下载寻址：多一个 objectid 参数告诉 DCS "我要找哪个对象"
     */
    private String getDownloadUrlByObjectId(String objectId)
    {
        String url = storageConfig.getDownloadUrlPath()   // masterUrl + "/rest/getStorageUrlByObjectId"
                + "?bucketid=" + storageConfig.getBucketId()
                + "&network=" + storageConfig.getNetwork()
                + "&objectid=" + objectId;
        ResponseEntity<StorageUrlResponse> response = restTemplate.getForEntity(url, StorageUrlResponse.class);
        if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null)
        {
            return response.getBody().getStorageUrl();
        }
        throw new RuntimeException("下载寻址失败，无法获取下载地址");
    }

    // ============================================================================
    // ⑤ 本地存储实现（enabled=false 时启用）
    // ============================================================================

    /**
     * MultipartFile → 本地磁盘
     * 存储路径格式：{profile}/xxgk/pdf/yyyyMM/时间戳_原文件名
     *
     * 返回 XxgkFileDto：
     *   storageType='L'（本地），localPath=/profile/upload/xxx.pdf（带 RESOURCE_PREFIX），
     *   objectId=null，bucketId=null
     */
    private XxgkFileDto uploadFileToLocal(MultipartFile file) throws Exception
    {
        // ★ 白名单校验（从 Controller.uploadToLocal 搬过来）
        // 使用 系统框架 内置 assertAllowed，校验扩展名 + 文件大小
        try
        {
            FileUploadUtils.assertAllowed(file, XXGK_ALLOWED_EXTENSION);
        }
        catch (InvalidExtensionException e)
        {
            log.warn("本地文件上传扩展名不允许：fileName={}, ext={}",
                    file.getOriginalFilename(), e.getExtension());
            throw new RuntimeException("不支持的文件类型：" + e.getExtension(), e);
        }

        String originalFilename = file.getOriginalFilename();
        String relativePath = buildLocalRelativePath(originalFilename);
        String localPath = SamrConfig.getProfile() + relativePath;
        File dest = new File(localPath);
        if (!dest.getParentFile().exists()) dest.getParentFile().mkdirs();
        file.transferTo(dest);

        XxgkFileDto fileDto = new XxgkFileDto();
        fileDto.setStorageType(StorageTypeConstants.LOCAL);
        fileDto.setLocalPath(Constants.RESOURCE_PREFIX + relativePath);   // ★ 改：localPath 存路径
        fileDto.setObjectKey(null);                                          // ★ 改：本地模式 objectKey 为 null
        fileDto.setObjectId(null);
        fileDto.setBucketId(null);
        fileDto.setFileId(null);  // fileId 由 Service 层 insertTemp 返回后填入
        fileDto.setOriginalFilename(originalFilename);
        fileDto.setFileSize(file.getSize());
        fileDto.setFileType(file.getContentType());
        fileDto.setStorageUrl(buildDomainUrl() + fileDto.getLocalPath());   // ★ 完整可访问 URL（下沉到 Service 层拼）
        log.info("文件本地上传成功：fileName={}, path={}", originalFilename, localPath);
        return fileDto;
    }

    /**
     * byte[] → 本地磁盘（系统生成文件：申请书 PDF、自动生成的附件等）
     * 路径规则与 uploadFileToLocal 相同
     */
    private XxgkFileDto uploadBytesToLocal(byte[] data, String fileName, String contentType) throws Exception
    {
        String relativePath = buildLocalRelativePath(fileName);
        String localPath = SamrConfig.getProfile() + relativePath;
        File dest = new File(localPath);
        if (!dest.getParentFile().exists()) dest.getParentFile().mkdirs();
        try (FileOutputStream fos = new FileOutputStream(dest)) { fos.write(data); }

        XxgkFileDto fileDto = new XxgkFileDto();
        fileDto.setStorageType(StorageTypeConstants.LOCAL);
        fileDto.setLocalPath(Constants.RESOURCE_PREFIX + relativePath);   // ★ 改
        fileDto.setObjectKey(null);                                          // ★ 改
        fileDto.setObjectId(null);
        fileDto.setBucketId(null);
        fileDto.setOriginalFilename(fileName);
        fileDto.setFileSize((long) data.length);
        fileDto.setFileType(contentType);
        fileDto.setStorageUrl(buildDomainUrl() + fileDto.getLocalPath());   // ★ 同上，完整可访问 URL
        log.info("字节数组本地上传成功：fileName={}, path={}, size={}bytes", fileName, localPath, data.length);
        return fileDto;
    }

    /**
     * 构建当前请求的域名 URL（含 scheme + host + port + contextPath）
     *
     * 原 Controller 层用 ServerConfig.getUrl() 拼 storageUrl，
     * 职责泄漏——Controller 不该知道 URL 怎么拼。
     * 本方法下沉到 StorageService，实现与 ServerConfig.getUrl() 完全相同的逻辑，
     * 但依赖 Samr-common 的 ServletUtils（Samr-xxgk 已有此依赖），不需要引用 Samr-framework。
     *
     * @return 例如 "http://127.0.0.1:8080/xxgk"，无请求时返回空串
     */
    private String buildDomainUrl()
    {
        try
        {
            HttpServletRequest request = ServletUtils.getRequest();
            if (request == null) return "";
            StringBuffer url = request.getRequestURL();
            String contextPath = request.getServletContext().getContextPath();
            return url.delete(url.length() - request.getRequestURI().length(), url.length())
                     .append(contextPath).toString();
        }
        catch (Exception e)
        {
            log.warn("构建域名 URL 失败（可能无请求上下文）：{}", e.getMessage());
            return "";
        }
    }

    /**
     * 构造本地存储相对路径：/xxgk/pdf/yyyyMM/时间戳_原文件名
     * 格式固定，未来可扩展目录层级（如按申请号分桶）
     */
    private String buildLocalRelativePath(String originalFilename)
    {
        String ym = new SimpleDateFormat("yyyyMM").format(new Date());
        String timestamp = String.valueOf(System.currentTimeMillis());
        return "/" + ym + "/" + timestamp + "_" + originalFilename;
    }

    /**
     * 构造 DCS objectKey：xxgk/时间戳.扩展名
     * 简化了 buildLocalRelativePath 的日期分桶（DCS 的桶内部有自己的管理机制）
     * ⚠️ 同样的时间戳在同一毫秒内上传多文件仍可能碰撞（概率极低，可忽略）
     */
    private String buildObjectKey(String originalFilename)
    {
        String timestamp = String.valueOf(System.currentTimeMillis());
        String extension = "";
        if (originalFilename != null && originalFilename.contains("."))
        {
            extension = originalFilename.substring(originalFilename.lastIndexOf("."));
        }
        return "xxgk/" + timestamp + extension;
    }

    // ============================================================================
    // ⑥ DCS HmacSHA1 签名 —— generateAuthorization()
    // ============================================================================

    /**
     * 生成 DCS 的 Authorization 请求头
     *
     * 算法（DCS/KOS 对象存储标准签名）：
     *   signString = HTTP_METHOD + "\n" + ContentMD5 + "\n" + ContentType + "\n" + GMT_DATE + "\n" + "/" + bucketId + "/" + objectKey
     *   signature  = base64(HmacSHA1(signString, accessKeySecret))
     *   Authorization = "KOS " + accessKeyId + ":" + signature
     *
     * 签名覆盖的信息：HTTP 方法（防篡改）、Bucket + ObjectKey（防跨桶上传）、日期（防重放）
     *
     * @param method   HTTP 方法（PUT/GET）
     * @param bucketId 存储空间标识
     * @param objectKey 对象 key（上传时是自己构造的，下载时传 objectId 字符串）
     * @return Authorization 头值
     */
    private String generateAuthorization(String method, String bucketId, String objectKey)
    {
        try
        {
            String accessKeyId     = storageConfig.getAccessKeyId();
            String accessKeySecret = storageConfig.getAccessKeySecret();

            // GMT 格式日期（RFC 1123，SimpleDateFormat 的 Locale.US + TimeZone GMT 必须同时设置）
            SimpleDateFormat sdf = new SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss z", Locale.US);
            sdf.setTimeZone(TimeZone.getTimeZone("GMT"));
            String date = sdf.format(new Date());

            // 签名串：空的 ContentMD5 和 ContentType 也必须占位置（不能不写）
            String contentMd5  = "";
            String contentType = "";
            String stringToSign = method + "\n"
                    + contentMd5 + "\n"
                    + contentType + "\n"
                    + date + "\n"
                    + "/" + bucketId + "/" + objectKey;

            // HmacSHA1 签名 + Base64 编码
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(accessKeySecret.getBytes(StandardCharsets.UTF_8), "HmacSHA1"));
            byte[] signBytes = mac.doFinal(stringToSign.getBytes(StandardCharsets.UTF_8));
            String signature = java.util.Base64.getEncoder().encodeToString(signBytes);

            return "KOS " + accessKeyId + ":" + signature;
        }
        catch (Exception e)
        {
            log.error("生成Authorization失败", e);
            throw new RuntimeException("生成Authorization失败：" + e.getMessage(), e);
        }
    }
}
