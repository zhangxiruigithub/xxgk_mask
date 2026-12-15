package com.samr.web.controller.xxgk;

import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import com.samr.common.annotation.Log;
import com.samr.common.core.controller.BaseController;
import com.samr.common.core.domain.AjaxResult;
import com.samr.common.enums.BusinessType;
import com.samr.common.utils.StringUtils;
import com.samr.xxgk.config.XxgkStorageConfig;
import com.samr.xxgk.constant.StorageTypeConstants;
import com.samr.xxgk.domain.XxgkAttach;
import com.samr.xxgk.domain.XxgkProcOrder;
import com.samr.xxgk.dto.XxgkFileDto;
import com.samr.xxgk.enums.AttachSourceEnum;
import com.samr.xxgk.enums.AttachTypeEnum;
import com.samr.xxgk.enums.SuppStatusEnum;
import com.samr.xxgk.service.IXxgkAttachService;
import com.samr.xxgk.service.IXxgkProcOrderService;
import com.samr.xxgk.service.IXxgkStorageService;
import com.samr.xxgk.utils.XxgkAttachTypeUtil;
import com.samr.xxgk.utils.XxgkImageWatermarkUtil;
import com.samr.xxgk.utils.XxgkPdfValidateUtil;
import com.samr.system.service.ISysConfigService;
import com.samr.common.exception.ServiceException;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * ============================================================================
 * XxgkUploadController —— 信息公开系统文件上传统一入口
 * ============================================================================
 *
 * 2 个端点（共用私有 doUpload）：
 *
 *   POST /xxgk/upload       —— 基础上传（已有 applyNo/orderNo，写库并返回 attachId）
 *   POST /xxgk/upload/temp  —— 暂存上传（新建申请场景 applyNo 未生成，applyNo=null 落库）
 *
 * ⭐ 当前版本仅暴露上述两个入口，overwrite / type / batch / attach\\/batch 等端点未对外提供；
 *    水印与证件类型校验统一在 doUpload 内完成（F-05-013）。
 *
 * 存储分叉（doUpload 内部，由 xxgk.storage.enabled 开关）：
 *   false → 本地磁盘（系统配置类.getProfile() + /xxgk/pdf/yyyyMM/时间戳_原文件名）
 *   true  → DCS 分布式存储（寻址 → HmacSHA1 签名 → RestTemplate PUT）
 *
 * 是否自动写 XXGK_ATTACH（saveAttachIfNeed 内部）：
 *   applyNo 和 orderNo 同时为空 → 纯存储（temp 模式），attachId=null
 *   有一个非空                 → 写表，返回 attachId
 *
 * ⭐ 补正场景自动回填 orderNo（saveAttachIfNeed 内部）：
 *   attachType=SUPPLEMENT_MAT 且 orderNo 前端没传
 *   → 查该 applyNo 下所有 WAIT_SUPP 办理单
 *   → 恰好 1 个时自动回填；多个时不回填（交给后续处理）
 *
 * 权限：所有上传端点都有 @PreAuthorize("@ss.hasPermi('xxgk:upload:add')")
 * ============================================================================
 */
@RestController
@RequestMapping("/xxgk/upload")
public class XxgkUploadController extends BaseController
{
    private static final Logger log = LoggerFactory.getLogger(XxgkUploadController.class);

    @Autowired
    private IXxgkStorageService storageService;       // 底层存储服务（DCS 或 本地）

    @Autowired
    private IXxgkAttachService attachService;        // 附件业务 Service（写 XXGK_ATTACH）

    @Autowired
    private XxgkStorageConfig storageConfig;          // 存储配置（enabled=true 切 DCS）

    @Autowired
    private IXxgkProcOrderService procOrderService;  // 办理单 Service（补正回填 orderNo 用）

    @Autowired
    private ISysConfigService configService;         // 系统参数（水印开关与文案，F-05-013）

    // ============================================================================
    // F-05-013 证件图片水印配置（sys_config）
    // ============================================================================
    /** 水印总开关：Y/N，缺省视为启用 */
    private static final String CONFIG_WATERMARK_ENABLED = "xxgk.upload.watermark.enabled";
    /** 身份证水印文案 */
    private static final String CONFIG_WATERMARK_IDCARD = "xxgk.upload.watermark.idcard.text";
    /** 营业执照水印文案（PDF 不加水印，此文案仅作用于图片） */
    private static final String CONFIG_WATERMARK_LICENSE = "xxgk.upload.watermark.license.text";
    /** 身份证默认文案（配置缺失/为空时兜底） */
    private static final String DEFAULT_IDCARD_WATERMARK = "仅供政府信息公开申请身份核验使用";
    /** 营业执照默认文案（配置缺失/为空时兜底） */
    private static final String DEFAULT_LICENSE_WATERMARK = "仅供政府信息公开申请主体资格核验使用";
    /** 附件单文件统一上限（10MB，图片/PDF/其他附件一致） */
    private static final long MAX_UPLOAD_FILE_SIZE = 10L * 1024 * 1024;
    /** 非证件类超限提示（与前端一致） */
    private static final String MSG_ATTACH_OVER_SIZE = "文件大小不能超过 10MB，请重新上传";

    // ============================================================================
    // ① 基础上传 —— POST /xxgk/upload
    // ============================================================================

    /**
     * 基础文件上传。
     *
     *   所有前端调用应迁移到 uploadTemp()，业务关联由 Service 层 batchPromoteTemp 完成。
     *   当前 4 个 edit 场景页面仍在调用本方法（详见中间文档第十一章）。
     *
     * 自动行为：
     *   携带 applyNo 或 orderNo → doUpload 存储 + saveAttachIfNeed 自动写 XXGK_ATTACH + 返回 attachId
     *   都为空               → doUpload 存储 + 不写表 + 返回 attachId=null
     *
     * @param file          必填：上传的文件
     * @param applyNo       可选：申请单号（业务关联）
     * @param orderNo       可选：办理单号（业务关联）
     * @param bizOperId     可选：业务操作记录 ID
     * @param attachType    可选：附件类型字典，缺省由 defaultValue 注入 APPLY_MAT；
     *                      取值必须在 AttachTypeEnum 内，否则直接拒收
     * @param attachSource  可选：附件来源字典（默认 APPLICANT）
     * @return AjaxResult 含 attachId/objectId/objectKey/bucketId 等完整元数据
     */
    @PreAuthorize("@ss.hasPermi('xxgk:upload:add')")
    @Log(title = "文件上传", businessType = BusinessType.IMPORT)
    @PostMapping
    public AjaxResult uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "applyNo", required = false) String applyNo,
            @RequestParam(value = "orderNo", required = false) String orderNo,
            @RequestParam(value = "bizOperId", required = false) Long bizOperId,
            @RequestParam(value = "attachType", required = false, defaultValue = "APPLY_MAT") String attachType,
            @RequestParam(value = "attachSource", required = false) String attachSource)
    {
        try
        {
            // ★ F-05-013：attachType 在此归一化并校验合法性，后续 doUpload / 落库 / 可见性判断复用同一值
            String attachTypeCode = requireValidAttachType(attachType);
            XxgkFileDto fileDto = doUpload(file, false, null, attachTypeCode, resolveWatermarkText(attachTypeCode));
            Long attachId = saveAttachIfNeed(fileDto, applyNo, orderNo, bizOperId, attachTypeCode, attachSource);
            return buildSuccessResult(fileDto, attachId);
        }
        catch (Exception e)
        {
            // 证件类拒收等业务提示直接返回，避免前端看到"上传失败："前缀
            if (e instanceof ServiceException)
            {
                // 业务拒收：WARN、不打堆栈，避免把证件类业务提示当系统故障
                log.warn("文件上传被拒收：{}", e.getMessage());
                return AjaxResult.error(e.getMessage());
            }
            log.error("文件上传失败", e);
            return AjaxResult.error("上传失败：" + e.getMessage());
        }
    }

    // ============================================================================
    // ⑤ 暂存模式（两阶段第一步）—— POST /xxgk/upload/temp
    // ============================================================================
    /**
     * 只存文件不写 XXGK_ATTACH 表，返回的 attachId=null。
     * 用于新建申请场景：用户选文件时 applyNo 还没生成，先存文件、
     * 把返回的元数据（objectKey/fileSize 等）暂存在前端，
     * 提交申请时统一打包传给 XxgkApplyDto.attachmentFiles，
     * 后端 insertXxgkApplyWithFiles() 再批量落库。
     *
     */
    @PreAuthorize("@ss.hasPermi('xxgk:upload:add')")
    @Log(title = "文件上传", businessType = BusinessType.IMPORT)
    @PostMapping("/temp")
    public AjaxResult uploadTemp(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "attachType", required = false, defaultValue = "APPLY_MAT") String attachType,
            @RequestParam(value = "attachSource", required = false, defaultValue = "APPLICANT") String attachSource)
    {
        try
        {
            // ★ F-05-013：temp 入口同样先归一化+校验，确保落库 ATTACH_TYPE 为合法字典值
            String attachTypeCode = requireValidAttachType(attachType);
            XxgkFileDto fileDto = doUpload(file, false, null, attachTypeCode, resolveWatermarkText(attachTypeCode));
            // ★ 改：temp 上传也写 XXGK_ATTACH（apply_no=null，delete_flg=0）
            // attachType/attachSource 由前端组件 prop 传入，defaultValue 兜底防漏传
            String createBy = com.samr.common.utils.SecurityUtils.getUsername();
            Long attachId = attachService.insertTemp(fileDto, createBy, attachTypeCode, attachSource);
            return buildSuccessResult(fileDto, attachId);   // ★ 改：attachId 不再是 null
        }
        catch (Exception e)
        {
            if (e instanceof ServiceException)
            {
                // 业务拒收：WARN、不打堆栈，避免把证件类业务提示当系统故障
                log.warn("文件上传被拒收：{}", e.getMessage());
                return AjaxResult.error(e.getMessage());
            }
            log.error("文件上传失败", e);
            return AjaxResult.error("上传失败：" + e.getMessage());
        }
    }

    // ============================================================================
    // 以下私有辅助方法
    // ============================================================================

    /**
     * 统一存储入口：根据 storageConfig.isEnabled() 分发到 DCS 或本地
     *
     * @param file       上传文件
     * @param overwrite  是否覆盖同名（仅 DCS 有意义）
     * @param storeType  存储类型 Standard/Archive/Cold（仅 DCS 有意义）
     * @return 文件元数据 DTO
     */
    /**
     * 统一存储入口：委托给 storageService.uploadFile
     *
     * ★ 改动：本地存储不再走 Controller 自己的 uploadToLocal，
     *        统一调 storageService.uploadFile(file, overwrite, storeType)
     *        storageService.uploadFile 内部已处理：
     *          - 白名单校验（XXGK_ALLOWED_EXTENSION）
     *          - 本地路径规则（/xxgk/pdf/yyyyMM/时间戳_原文件名）
     *          - DCS 路径规则 + 签名上传
     *
     * storageUrl 拼接已下沉到 StorageService.buildDomainUrl()，Controller 零感知
     */
    private XxgkFileDto doUpload(MultipartFile file, boolean overwrite, String storeType,
                                 String attachType, String watermarkText) throws Exception
    {
        // ── F-05-013 证件类分支（必须早于 storageService 物理写入）─────────────
        // ★ 统一上限：图片 / PDF / 其它附件一律 10MB；必须在 getBytes() 之前判断
        if (file.getSize() > MAX_UPLOAD_FILE_SIZE)
        {
            String typeForSize = XxgkAttachTypeUtil.normalize(attachType);
            throw new ServiceException(XxgkAttachTypeUtil.isCertificate(typeForSize)
                    ? XxgkAttachTypeUtil.messageOf(typeForSize) : MSG_ATTACH_OVER_SIZE);
        }
        // 证件类：扩展名白名单 + 内容/扩展名一致性校验（防伪造扩展名绕过前端 accept）
        // attachType 已在入口归一化并校验，这里再次归一只为防御性保持一致
        String certType = XxgkAttachTypeUtil.normalize(attachType);
        if (XxgkAttachTypeUtil.isCertificate(certType))
        {
            String fileName = file.getOriginalFilename();
            String ext = extensionOf(fileName);
            byte[] bytes = file.getBytes();
            boolean pdf = XxgkPdfValidateUtil.isPdf(bytes);
            validateCertFile(certType, ext, bytes, pdf);

            // 营业执照 PDF：原样存储，仅做大小/可解析性（加密一律拒收）/页数校验，不加水印、不重写
            if (pdf)
            {
                validateLicensePdf(bytes);
                return storageService.uploadBytes(bytes, fileName, "application/pdf");
            }
            // 证件图片：加水印后写盘；处理失败直接拒收，禁止原图落盘
            if (StringUtils.isNotEmpty(watermarkText))
            {
                byte[] watermarked = watermark(bytes, attachType, watermarkText);
                return storageService.uploadBytes(watermarked, fileName, contentTypeOf(watermarked));
            }
            // 总开关关闭：不加水印，但仍只允许 JPG/PNG，按实际内容落盘
            return storageService.uploadBytes(bytes, fileName, contentTypeOf(bytes));
        }

        // 非证件类：保持原有存储逻辑
        // 统一委托给 StorageService（内部根据 storageConfig.isEnabled() 分发）
        XxgkFileDto fileDto;
        if (StringUtils.isNotEmpty(storeType))
        {
            fileDto = storageService.uploadFile(file, storeType);
        }
        else
        {
            fileDto = storageService.uploadFile(file, overwrite);
        }
        // storageUrl 已由 StorageService 层拼好（本地模式 = 域名 + localPath，DCS = null）

        return fileDto;
    }

    // ============================================================================
    // F-05-013 证件水印 / 营业执照 PDF 校验 私有方法
    // ============================================================================

    /**
     * 解析指定附件类型的水印文案。
     *
     * @param attachType 附件类型
     * @return 非证件类或总开关关闭时返回 null（表示不加水印）
     */
    private String resolveWatermarkText(String attachType)
    {
        String type = XxgkAttachTypeUtil.normalize(attachType);
        if (!XxgkAttachTypeUtil.isCertificate(type))
        {
            return null;
        }
        if (!isWatermarkEnabled())
        {
            log.info("证件图片水印已关闭（{} = N），附件按原样存储", CONFIG_WATERMARK_ENABLED);
            return null;
        }
        boolean idCard = AttachTypeEnum.ID_CARD.getCode().equals(type);
        String key = idCard ? CONFIG_WATERMARK_IDCARD : CONFIG_WATERMARK_LICENSE;
        String defaultValue = idCard ? DEFAULT_IDCARD_WATERMARK : DEFAULT_LICENSE_WATERMARK;
        String text = readConfigSafely(key);
        return StringUtils.isNotEmpty(text) && StringUtils.isNotEmpty(text.trim()) ? text.trim() : defaultValue;
    }

    /**
     * 安全读取系统参数：读取异常时返回 null，由调用方使用默认值兜底，绝不阻断上传。
     */
    private String readConfigSafely(String key)
    {
        try
        {
            return configService.selectConfigByKey(key);
        }
        catch (Exception e)
        {
            log.warn("读取系统参数失败，使用默认值兜底：key={}, reason={}", key, e.getMessage());
            return null;
        }
    }

    /**
     * 归一化并校验 attachType；非法值转业务异常（拒收）。
     */
    private String requireValidAttachType(String attachType)
    {
        try
        {
            return XxgkAttachTypeUtil.requireValid(attachType);
        }
        catch (IllegalArgumentException e)
        {
            throw new ServiceException(e.getMessage());
        }
    }

    /**
     * 水印总开关：缺省视为启用；显式配置 N/false/0 时关闭。
     */
    private boolean isWatermarkEnabled()
    {
        String value = readConfigSafely(CONFIG_WATERMARK_ENABLED);
        if (StringUtils.isEmpty(value))
        {
            // 未配置或读取异常：按启用处理，保证证件水印默认生效
            return true;
        }
        String flag = value.trim();
        return !("N".equalsIgnoreCase(flag) || "false".equalsIgnoreCase(flag) || "0".equals(flag));
    }

    /**
     * 取小写扩展名（不含点）；无扩展名返回空串。
     */
    private String extensionOf(String fileName)
    {
        if (StringUtils.isEmpty(fileName) || fileName.lastIndexOf('.') < 0)
        {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase();
    }

    /**
     * 证件类扩展名白名单 + 内容/扩展名一致性校验。
     *
     * 目的：前端 accept/beforeUpload 可被直调接口绕过，后端必须独立判定；
     *      同时防止"改名伪装"（.pdf 实为 JPG、.jpg 实为 PDF）导致 FILE_EXT 与实际内容不符。
     *
     * @param attachType 附件类型
     * @param ext        扩展名（小写，不含点）
     * @param bytes      文件字节
     * @param pdf        文件头是否为 %PDF-
     */
    private void validateCertFile(String attachType, String ext, byte[] bytes, boolean pdf)
    {
        boolean idCard = AttachTypeEnum.ID_CARD.getCode().equals(attachType);
        if (idCard)
        {
            if (!"jpg".equals(ext) && !"jpeg".equals(ext) && !"png".equals(ext))
            {
                throw new ServiceException(XxgkAttachTypeUtil.MSG_IDCARD_INVALID);
            }
        }
        else if (!"jpg".equals(ext) && !"jpeg".equals(ext) && !"png".equals(ext) && !"pdf".equals(ext))
        {
            throw new ServiceException(XxgkAttachTypeUtil.MSG_LICENSE_INVALID);
        }

        // 扩展名与内容必须一致
        if ("pdf".equals(ext) != pdf)
        {
            throw new ServiceException("文件内容与扩展名不一致，请重新上传");
        }
        if (pdf)
        {
            // PDF 只在营业执照分支放行（身份证上面已排除 pdf 扩展名）
            return;
        }
        String imageType = XxgkImageWatermarkUtil.detectImageType(bytes);
        if (imageType == null)
        {
            throw new ServiceException("仅支持 JPG/PNG 格式图片，请重新选择");
        }
        boolean pngExt = "png".equals(ext);
        if (pngExt != XxgkImageWatermarkUtil.TYPE_PNG.equals(imageType))
        {
            throw new ServiceException("文件内容与扩展名不一致，请重新上传");
        }
    }

    /**
     * 按内容判定图片的 Content-Type。
     */
    private String contentTypeOf(byte[] bytes)
    {
        return XxgkImageWatermarkUtil.TYPE_PNG.equals(XxgkImageWatermarkUtil.detectImageType(bytes))
                ? "image/png" : "image/jpeg";
    }

    /**
     * 调用工具类加水印；失败转为业务异常（拒收），并记录 WARN 日志。
     */
    private byte[] watermark(byte[] bytes, String attachType, String watermarkText)
    {
        try
        {
            String date = new SimpleDateFormat("yyyy-MM-dd").format(new Date());
            return XxgkImageWatermarkUtil.watermark(bytes, watermarkText, date);
        }
        catch (OutOfMemoryError e)
        {
            // 捕获后立即中止本次请求并释放引用，绝不继续后续处理
            log.error("证件图片处理内存不足，本次上传已拒收：attachType={}", attachType);
            throw new ServiceException("图片过大，请压缩后重新上传");
        }
        catch (RuntimeException e)
        {
            // 覆盖 IllegalArgumentException 及运行期异常（如 NegativeArraySize），统一按拒收处理
            log.warn("证件图片水印处理失败：attachType={}, reason={}", attachType, e.getMessage());
            // 需求要求证件类落盘必带水印，处理失败直接拒收，不能降级存原图
            throw new ServiceException(e.getMessage() == null ? "图片处理失败，请重新上传" : e.getMessage());
        }
    }

    /**
     * 营业执照 PDF 校验：大小、可解析性、页数（委托 XxgkPdfValidateUtil，便于单元测试）。
     *
     * 说明：PDF 不加水印、不重写文件；系统不接受加密 PDF，但不做"已加密"专门识别与提示，
     *      统一按"无法解析"通用拒收处理。
     */
    private void validateLicensePdf(byte[] pdfBytes)
    {
        try
        {
            XxgkPdfValidateUtil.validate(pdfBytes);
        }
        catch (IllegalArgumentException e)
        {
            throw new ServiceException(e.getMessage());
        }
    }

    // ============================================================================
    // 以下私有辅助方法
    // ============================================================================

    /**
     * 条件落库 + 补正场景自动回填 orderNo
     *
     * 落库条件：applyNo 和 orderNo 同时为空 → 不落库，返回 null
     *          有一个非空               → INSERT XXGK_ATTACH，返回 attachId
     *
     * ⭐ 补正场景自动回填（AttachTypeEnum.SUPPLEMENT_MAT）：
     *   前端没传 orderNo，只传了 applyNo + attachType=SUPPLEMENT_MAT
     *   → 查该 applyNo 下所有 WAIT_SUPP（等待补正）状态的办理单
     *   → 恰好 1 个时自动把该办理单的 orderNo 回填进 XXGK_ATTACH.order_no
     *   → 多个 WAIT_SUPP 办理单时不回填（waitSuppCount > 1 → break），交给后续流程逐个分配
     *   → 0 个时不回填（新申请刚创建、还没进入补正状态）
     *
     * @return attachId（XXGK_ATTACH 主键），无需关联业务时返回 null
     */
    private Long saveAttachIfNeed(XxgkFileDto fileDto, String applyNo, String orderNo, Long bizOperId,
                                   String attachType, String attachSource)
    {
        // 没有业务关联 → 纯存储（temp 模式），不落 XXGK_ATTACH
        if (StringUtils.isEmpty(applyNo) && StringUtils.isEmpty(orderNo))
        {
            return null;
        }

        // ---- 补正材料场景：自动回填唯一 WAIT_SUPP 办理单的 orderNo ----
        String resolvedOrderNo = orderNo;
        if (AttachTypeEnum.SUPPLEMENT_MAT.getCode().equals(attachType)
                && StringUtils.isEmpty(resolvedOrderNo)
                && StringUtils.isNotEmpty(applyNo))
        {
            List<XxgkProcOrder> orders = procOrderService.selectByApplyNo(applyNo);
            if (orders != null)
            {
                XxgkProcOrder waitSuppOrder = null;
                int waitSuppCount = 0;
                for (XxgkProcOrder o : orders)
                {
                    if (SuppStatusEnum.WAIT_SUPP.getCode().equals(o.getSuppStatus()))
                    {
                        waitSuppOrder = o;
                        waitSuppCount++;
                        if (waitSuppCount > 1)
                        {
                            break;  // 多个 WAIT_SUPP 办理单 → 不回填，交给后续处理
                        }
                    }
                }
                // 恰好 1 个 WAIT_SUPP → 自动回填
                if (waitSuppCount == 1 && waitSuppOrder != null)
                {
                    resolvedOrderNo = waitSuppOrder.getOrderNo();
                }
            }
        }

        // ---- 构造 XXGK_ATTACH 记录并 INSERT ----
        XxgkAttach attach = new XxgkAttach();
        attach.setApplyNo(applyNo);
        attach.setOrderNo(resolvedOrderNo);
        attach.setBizOperId(bizOperId);
        // ★ 存储定位：根据 fileDto.storageType 决定填 LOCAL_PATH 还是 OBJECT_KEY
        String storageType = fileDto.getStorageType();
        attach.setStorageType(storageType);
        if (StorageTypeConstants.LOCAL.equals(storageType))
        {
            attach.setLocalPath(fileDto.getLocalPath());   // 本地模式
        }
        else
        {
            attach.setObjectKey(fileDto.getObjectKey());   // DCS 模式
            attach.setObjectId(fileDto.getObjectId());
            attach.setBucketId(fileDto.getBucketId());
        }
        // 文件信息
        attach.setFileName(fileDto.getOriginalFilename());   // 展示用原始文件名（FILE_NAME 字段）
        attach.setFileSize(fileDto.getFileSize());
        attach.setContentType(fileDto.getFileType());
        attach.setFileExt(extractFileExt(fileDto.getOriginalFilename()));
        // 预览 URL：本地存储存完整 URL，DCS 为空（后续通过 objectId 获取）
        attach.setPreviewUrl(fileDto.getStorageUrl());
        // 附件类型/来源（无值时用枚举默认值）
        attach.setAttachType(StringUtils.isNotEmpty(attachType) ? attachType : AttachTypeEnum.APPLY_MAT.getCode());
        attach.setAttachSource(StringUtils.isNotEmpty(attachSource) ? attachSource : AttachSourceEnum.APPLICANT.getCode());
        attach.setUploadStatus(1);   // 已上传
        // 外网可见标记按附件类型判定：申请人材料/补正通知/答复书/延期告知书=1，征询类等内部文书=0
        attach.setDisplayFlg(AttachTypeEnum.isOuterVisible(attach.getAttachType()) ? 1 : 0);
        // ★ 审计字段（insertAttach SQL 已改硬写 CREATE_BY，必须塞！）
        attach.setCreateBy(com.samr.common.utils.SecurityUtils.getUsername());
        attach.setUpdateBy(com.samr.common.utils.SecurityUtils.getUsername());
        attach.setDownloadCount(0);  // 下载次数初始 0
        attachService.insertAttach(attach);
        return attach.getId();
    }

    /**
     * 提取文件扩展名（不含点）
     * 例：申请材料.pdf → pdf；image.tar.gz → gz
     */
    private String extractFileExt(String fileName)
    {
        if (StringUtils.isNotEmpty(fileName) && fileName.contains("."))
        {
            return fileName.substring(fileName.lastIndexOf(".") + 1);
        }
        return "";
    }

    /**
     * 组装成功响应
     * 返回给前端的字段对应 XxgkFileUpload 组件 handleUploadSuccess() 里的 attachObj 构造
     */
    private AjaxResult buildSuccessResult(XxgkFileDto fileDto, Long attachId)
    {
        AjaxResult ajax = AjaxResult.success();
        ajax.put("attachId", attachId);                   // 持久化主键（temp 时 null）
        ajax.put("objectId", fileDto.getObjectId());      // DCS objectId（本地 null）
        ajax.put("objectKey", fileDto.getObjectKey());    // 文件路径/键
        ajax.put("bucketId", fileDto.getBucketId());      // DCS bucketId（本地 null）
        ajax.put("originalFilename", fileDto.getOriginalFilename());
        ajax.put("fileSize", fileDto.getFileSize());
        ajax.put("fileType", fileDto.getFileType());
        ajax.put("url", fileDto.getStorageUrl());         // 本地存储时完整 URL（DCS null）
        return ajax;
    }
}
