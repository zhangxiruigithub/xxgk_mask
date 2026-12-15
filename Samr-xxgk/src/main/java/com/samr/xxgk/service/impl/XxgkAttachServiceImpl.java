package com.samr.xxgk.service.impl;

import java.io.OutputStream;
import java.util.List;
import javax.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import com.samr.common.config.SamrConfig;
import com.samr.common.constant.Constants;
import com.samr.common.utils.StringUtils;
import com.samr.common.utils.file.FileUtils;
import com.samr.xxgk.constant.StorageTypeConstants;
import com.samr.xxgk.domain.XxgkAttach;
import com.samr.xxgk.dto.XxgkFileDto;
import com.samr.xxgk.enums.AttachSourceEnum;
import com.samr.xxgk.enums.AttachTypeEnum;
import com.samr.xxgk.mapper.XxgkAttachMapper;
import com.samr.xxgk.service.IXxgkAttachService;
import com.samr.xxgk.service.IXxgkStorageService;

/**
 * ============================================================================
 * XxgkAttachServiceImpl —— 附件业务 Service
 * ============================================================================
 *
 * 四类职责：
 *
 *   ① XXGK_ATTACH 表 CRUD（mapper 层标准操作）
 *
 *   ② ★ temp 附件写入 + 转正
 *      insertTemp()          —— temp 上传时写一条 apply_no=null 的记录
 *      batchPromoteTemp()    —— 保存申请单时批量把 temp 附件和正式 applyNo 关联
 *      physicalDeleteByIds() —— 物理删 DB 记录（批处理清理孤儿用）
 *
 *   ③ 批量保存临时文件（两阶段上传第二步）
 *      batchSaveAttaches() —— 事务内循环 INSERT，全部成功才提交
 *      用在 OA 文书上传：temp 上传 → 对话框确定 → JSON 入参批量落库
 *
 *   ④ ⭐ 下载/预览核心分叉
 *      downloadFile() / previewFile() → 都委托 writeFileToResponse()
 *
 *      writeFileToResponse() 内部根据 attach.storageType 自动分发：
 *        storageType='D' → DCS 下载（读 OBJECT_KEY）
 *        storageType='L' → 本地磁盘下载（读 LOCAL_PATH）
 *
 *      Content-Disposition 区分：
 *        inlinePreview=true → inline（浏览器内嵌渲染，用于预览）
 *        inlinePreview=false → attachment（触发下载对话框，下载后 +1 downloadCount）
 *
 * 存储模式字段约定（XXGK_ATTACH）：
 *   STORAGE_TYPE='D'（DCS）： OBJECT_KEY=DCS 对象key，OBJECT_ID=DCS 对象ID，BUCKET_ID=桶ID，LOCAL_PATH=null
 *   STORAGE_TYPE='L'（本地）：LOCAL_PATH=/profile/upload/xxx.pdf，OBJECT_KEY=null，OBJECT_ID=null，BUCKET_ID=null
 *
 * 存储类型常量：{@link com.samr.xxgk.constant.StorageTypeConstants}
 * ============================================================================
 */
@Service
public class XxgkAttachServiceImpl implements IXxgkAttachService
{
    private static final Logger log = LoggerFactory.getLogger(XxgkAttachServiceImpl.class);

    @Autowired
    private XxgkAttachMapper attachMapper;

    @Autowired
    private IXxgkStorageService storageService;  // 底层存储（DCS 或 本地）

    // ============================================================================
    // ① CRUD —— 标准 MyBatis Mapper 操作
    // ============================================================================

    @Override
    public int insertAttach(XxgkAttach attach) { return attachMapper.insertAttach(attach); }

    // ============================================================================
    // ② ★ temp 附件写入 + 转正 + 物理删除（本次新增）
    // ============================================================================

    /**
     * ★ 写入 temp 附件记录（apply_no=null，delete_flg=0）
     * 供 XxgkUploadController.uploadTemp 调用
     *
     * 职责：把 doUpload 返回的物理文件定位信息，写一条 XXGK_ATTACH 记录。
     *       STORAGE_TYPE 由 fileDto.getStorageType() 决定（'L' 本地 / 'D' DCS），
     *       然后自动选择填 localPath 还是 objectKey。
     *
     *       attachType / attachSource 由前端 XxgkFileUpload 组件 prop 传入：
     *         父组件给"身份证正面上传"组件设 attachType="ID_CARD"
     *         给"营业执照上传"组件设 attachType="ENT_LICENSE"
     *         后端 defaultValues 兜底 "APPLY_MAT" / "APPLICANT"
     *
     * 调用链路：
     *   前端 prop attachType/attachSource
     *     → POST /xxgk/upload/temp?attachType=ID_CARD&attachSource=APPLICANT
     *     → XxgkUploadController.uploadTemp(..., attachType, attachSource)
     *     → attachService.insertTemp(fileDto, createBy, attachType, attachSource)
     *
     * @param fileDto      doUpload 返回的物理文件定位信息（含 storageType/localPath/objectKey 等）
     * @param createBy     操作人用户名（Service 层统一塞，Mapper XML 硬写 CREATE_BY）
     * @param attachType   附件类型（AttachTypeEnum 字典值，如 ID_CARD / APPLY_MAT）
     * @param attachSource 附件来源（AttachSourceEnum 字典值，如 APPLICANT / HANDLER）
     * @return 新生成的 attachId（Mapper XML 用了 useGeneratedKeys，insertAttach 后自动回填）
     */
    @Override
    public Long insertTemp(XxgkFileDto fileDto, String createBy, String attachType, String attachSource)
    {
        XxgkAttach attach = new XxgkAttach();

        // 1) 存储定位：根据 STORAGE_TYPE 决定填 LOCAL_PATH 还是 OBJECT_KEY
        String storageType = StringUtils.isNotEmpty(fileDto.getStorageType())
                ? fileDto.getStorageType()
                : StorageTypeConstants.LOCAL;  // 默认本地（兜底）
        attach.setStorageType(storageType);

        if (StorageTypeConstants.LOCAL.equals(storageType))
        {
            // 本地模式：LOCAL_PATH=/profile/upload/xxx.pdf，OBJECT_KEY=null
            attach.setLocalPath(fileDto.getLocalPath());
        }
        else if (StorageTypeConstants.DCS.equals(storageType))
        {
            // DCS 模式：OBJECT_KEY=DCS 对象key，OBJECT_ID=DCS 对象ID，BUCKET_ID=桶ID
            attach.setObjectKey(fileDto.getObjectKey());
            attach.setObjectId(fileDto.getObjectId());
            attach.setBucketId(fileDto.getBucketId());
        }

        // 2) 文件元数据
        attach.setFileName(fileDto.getOriginalFilename());
        attach.setFileSize(fileDto.getFileSize());
        attach.setContentType(fileDto.getFileType());
        attach.setFileExt(extractExt(fileDto.getOriginalFilename()));
        attach.setPreviewUrl(fileDto.getStorageUrl());  // 本地有 URL，DCS 为空

        // 3) 业务元数据（★ 前端直接传进来，不再硬编码占位值）
        attach.setAttachType(StringUtils.isNotEmpty(attachType)   ? attachType   : AttachTypeEnum.APPLY_MAT.getCode());
        attach.setAttachSource(StringUtils.isNotEmpty(attachSource) ? attachSource : AttachSourceEnum.APPLICANT.getCode());
        attach.setUploadStatus(1);
        // 外网可见标记按附件类型判定：申请人材料/补正通知/答复书/延期告知书=1，征询类等内部文书=0
        attach.setDisplayFlg(AttachTypeEnum.isOuterVisible(attach.getAttachType()) ? 1 : 0);
        attach.setDownloadCount(0);

        // 4) 审计字段
        attach.setCreateBy(createBy);
        // ← createTime / updateTime 由 Mapper XML 硬写 SYSDATE，Java 不塞

        attachMapper.insertAttach(attach);
        log.info("temp 附件写入成功：attachId={}, storageType={}, attachType={}, fileName={}",
                attach.getId(), storageType, attachType, fileDto.getOriginalFilename());
        return attach.getId();
    }

    /**
     * ★ 批量转正 temp 附件
     * 把 apply_no=null 的 temp 附件和正式申请单关联起来
     *
     * 调用链路：
     *   XxgkApplyServiceImpl.insertXxgkApplyWithFiles → 本方法
     *
     * 安全说明：底层 SQL 会加 (APPLY_NO IS NULL OR '') AND DELETE_FLG = 0
     *         所以已转正的 / 已删除的 / 有 applyNo 的记录不会被误改
     *         这也意味着：实际更新行数可能小于 attachIds.size()
     *
     * @param applyNo    目标申请单号
     * @param attachIds  要转正的 temp attach ID 列表
     * @return 实际更新的行数
     */
    @Override
    public int batchPromoteTemp(String applyNo, String orderNo, List<Long> attachIds, String updateBy)
    {
        if (attachIds == null || attachIds.isEmpty())
        {
            log.debug("batchPromoteTemp 跳过：attachIds 为空，applyNo={}", applyNo);
            return 0;
        }
        int rows = attachMapper.batchPromoteTemp(applyNo, orderNo, attachIds, updateBy);
        log.info("batchPromoteTemp 完成：applyNo={}, orderNo={}, 共请求 {} 条，实际更新 {} 条",
                applyNo, orderNo, attachIds.size(), rows);
        return rows;
    }

    /**
     * ★ 物理删除 XXGK_ATTACH 记录（仅限孤儿清理）
     *
     * ⚠️ 前置条件：调用方必须先物理删除磁盘/DCS 上的物理文件！
     *   本方法只做 DB 层 DELETE，不碰物理文件。
     *
     * 调用方：定时清理任务（批处理 delete_flg=1 且 apply_no 为空的孤儿）
     *
     * @param ids 要物理删的 attach ID 列表（为空则直接跳过）
     * @return 删除行数
     */
    @Override
    public int physicalDeleteByIds(List<Long> ids)
    {
        if (ids == null || ids.isEmpty()) return 0;
        return attachMapper.physicalDeleteByIds(ids);
    }

    @Override
    public int updateAttach(XxgkAttach attach)  { return attachMapper.updateAttach(attach); }

    @Override
    public XxgkAttach selectAttachById(Long id)  { return attachMapper.selectAttachById(id); }

    @Override
    public List<XxgkAttach> selectAttachList(XxgkAttach attach) { return attachMapper.selectAttachList(attach); }

    @Override
    public List<XxgkAttach> selectAttachByApplyNo(String applyNo) {
        XxgkAttach query = new XxgkAttach();
        query.setApplyNo(applyNo);
        query.setDisplayFlg(1);
        return attachMapper.selectAttachList(query);
    }

    @Override
    public List<XxgkAttach> selectAttachByOrderNo(String orderNo) {
        XxgkAttach query = new XxgkAttach();
        query.setOrderNo(orderNo);
        return attachMapper.selectAttachList(query);
    }

    @Override
    public int deleteAttachById(Long id, String updateBy) { return attachMapper.deleteAttachById(id, updateBy); }

    @Override
    public int deleteAttachByIds(Long[] ids, String updateBy) { return attachMapper.deleteAttachByIds(ids, updateBy); }

    @Override
    public int updateDownloadCount(Long id) { return attachMapper.updateDownloadCount(id); }

    @Override
    public int updatePreviewUrl(Long id, String previewUrl) { return attachMapper.updatePreviewUrl(id, previewUrl); }

    @Override
    public int updatePageCount(Long id, Integer pageCount) { return attachMapper.updatePageCount(id, pageCount); }

    /** 从文件名取扩展名（不含点），如 申请材料.pdf → pdf */
    private static String extractExt(String originalFilename)
    {
        if (StringUtils.isEmpty(originalFilename)) return "";
        int idx = originalFilename.lastIndexOf('.');
        if (idx < 0 || idx == originalFilename.length() - 1) return "";
        return originalFilename.substring(idx + 1);
    }

    // ============================================================================
    // ③ 下载/预览（核心分叉逻辑）
    // ============================================================================

    /**
     * 下载附件（attachment 方式，触发浏览器下载）
     * Service 层不做权限校验（Controller 层 checkAccessPermission 已做）
     * 下载完成后自动 XXGK_ATTACH.download_count +1
     */
    @Override
    public void downloadFile(Long id, HttpServletResponse response) throws Exception
    {
        writeFileToResponse(id, response, false);  // inlinePreview=false → 下载
        attachMapper.updateDownloadCount(id);
    }

    /**
     * 预览附件（inline 方式，浏览器内嵌显示）
     * 不更新 downloadCount（那是下载的语义）
     */
    @Override
    public void previewFile(Long id, HttpServletResponse response) throws Exception
    {
        writeFileToResponse(id, response, true);   // inlinePreview=true → 预览
    }

    /**
     * ⭐ 核心方法：根据存储模式从 XXGK_ATTACH 拿到的元数据里决定物理文件从哪取
     *
     * 分叉规则：**看 attach.storageType**
     *   storageType='D' → DCS 分布式存储（读 OBJECT_KEY）
     *   storageType='L' → 本地磁盘（读 LOCAL_PATH）
     *   storageType 为空 → 兜底走本地磁盘（兼容历史数据：没 STORAGE_TYPE 字段的旧记录）
     *
     * 这种"看 STORAGE_TYPE"分发的好处：
     *   - 语义明确：字段名就是存储类型
     *   - 为未来 MinIO 等第三种存储预留扩展点（加 else if 'M' 就行）
     *   - 迁移历史数据时 STORAGE_TYPE 可以先批量回填，业务代码零改动
     *
     * @param id             XXGK_ATTACH 主键
     * @param response       HTTP 响应（直接写文件流）
     * @param inlinePreview  true=inline 预览  false=attachment 下载
     */
    private void writeFileToResponse(Long id, HttpServletResponse response, boolean inlinePreview) throws Exception
    {
        // 1) 先查元数据
        XxgkAttach attach = attachMapper.selectAttachById(id);
        if (attach == null) throw new RuntimeException("附件不存在");

        // 2) 取下载文件名（从 FILE_NAME 字段取原始名，如果是路径就截出最后一段）
        String downloadName = StringUtils.isNotEmpty(attach.getFileName())
                ? attach.getFileName()
                : "download";
        if (downloadName.contains("/")) {
            downloadName = downloadName.substring(downloadName.lastIndexOf("/") + 1);
        }

        // 3) 设置 Content-Type + Content-Disposition
        if (inlinePreview) {
            // preview：保留原始 MIME + inline（浏览器自己决定怎么渲染）
            String mimeType = StringUtils.isNotEmpty(attach.getContentType())
                    ? attach.getContentType()
                    : MediaType.APPLICATION_OCTET_STREAM_VALUE;
            response.setContentType(mimeType);
            response.setHeader("Content-Disposition", "inline; filename=\""
                    + java.net.URLEncoder.encode(downloadName, "UTF-8") + "\"");
            response.setHeader("Cache-Control", "max-age=86400");   // 预览允许浏览器缓存 1 天
        } else {
            // download：强制 octet-stream + attachment（浏览器弹另存为对话框）
            response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
            FileUtils.setAttachmentResponseHeader(response, downloadName);
        }

        // 4) Content-Length（浏览器进度条、Nginx 代理优化用）
        if (attach.getFileSize() != null) {
            response.setContentLength(attach.getFileSize().intValue());
        }

        // ⭐ 分叉点：STORAGE_TYPE='D' → DCS；否则（'L' 或空）→ 本地磁盘
        String storageType = attach.getStorageType();
        if (StorageTypeConstants.DCS.equals(storageType) && StringUtils.isNotEmpty(attach.getObjectKey())) {
            // ---- DCS 分布式存储 ----
            byte[] bytes = storageService.downloadBytes(attach.getObjectId(), attach.getObjectKey());
            try (OutputStream os = response.getOutputStream()) {
                os.write(bytes);
                os.flush();
            }
        } else {
            // ---- 本地磁盘 ----
            String localPath = SamrConfig.getProfile();
            // LOCAL_PATH 存的是 /profile/upload/xxx.pdf（带 RESOURCE_PREFIX 前缀），
            // 需要去掉前缀后拼 系统框架 profile 目录得到完整物理路径
            // 兜底：历史数据可能 LOCAL_PATH 为空但 OBJECT_KEY 有值，这里做个兼容
            String resource = StringUtils.isNotEmpty(attach.getLocalPath())
                    ? attach.getLocalPath()
                    : StringUtils.isNotEmpty(attach.getObjectKey())
                            ? attach.getObjectKey()
                            : attach.getFileName();
            String downloadPath = localPath + StringUtils.substringAfter(resource, Constants.RESOURCE_PREFIX);
            FileUtils.writeBytes(downloadPath, response.getOutputStream());
        }
    }
}
