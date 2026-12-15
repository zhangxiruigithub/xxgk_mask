package com.samr.xxgk.state.rule;

import com.samr.common.config.SamrConfig;
import com.samr.common.constant.Constants;
import com.samr.common.utils.StringUtils;
import com.samr.xxgk.constant.StorageTypeConstants;
import com.samr.xxgk.domain.XxgkApply;
import com.samr.xxgk.domain.XxgkAttach;
import com.samr.xxgk.domain.XxgkProcOrder;
import com.samr.xxgk.dto.XxgkFileDto;
import com.samr.xxgk.enums.ApplyStatusEnum;
import com.samr.xxgk.enums.ProcOrderStatusEnum;
import com.samr.xxgk.enums.StatusEventEnum;
import com.samr.xxgk.service.IXxgkAttachService;
import com.samr.xxgk.service.IXxgkPdfService;
import com.samr.xxgk.service.IXxgkStorageService;
import com.samr.xxgk.state.AbstractStateRule;
import com.samr.xxgk.state.TriggerContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 生成申请文书规则
 *
 * 触发条件：办理单状态为 TRANSFERRED（已分拨）
 * 执行逻辑：
 *   1. 将当前时间写入办理单 start_oa_at 字段
 *   2. 生成申请书 PDF 并存入申请单的附件中（attach_type=APPLY_PDF）
 *   3. 将办理单状态修改为 PROCESSING（处理中）
 */
@Slf4j
@Component
public class GenerateUploadPdfRule extends AbstractStateRule
{
    @Autowired
    private IXxgkPdfService pdfService;

    @Autowired
    private IXxgkStorageService storageService;

    @Autowired
    private IXxgkAttachService attachService;

    @Override
    public String getEventCode()
    {
        return StatusEventEnum.GENERATE_UPLOAD_PDF.getCode();
    }

    @Override
    public boolean evaluate(TriggerContext context)
    {
        String applyNo = context.getApplyNo();
        String orderNo = context.getOrderNo();
        String applyStatus = getCurrentProcStatus(orderNo);
        if (!ApplyStatusEnum.TRANSFERRED.getCode().equals(applyStatus)) {
            return false;
        }
        if (orderNo != null) {
            String procStatus = getCurrentProcStatus(orderNo);
            return ProcOrderStatusEnum.TRANSFERRED.getCode().equals(procStatus);
        }
        return true;
    }

    @Override
    @SuppressWarnings("unchecked")
    /**
     * 处理流程：
     * 1. 获取申请单信息
     * 2. 获取办理单信息
     * 3. 生成pdf文件并上传到服务器
     * 4. 状态转换 设置startOaAt时间； 设置办理单状态为：办理中
     */
    public void execute(TriggerContext context)
    {
        String applyNo = context.getApplyNo();
        String orderNo = context.getOrderNo();
        String operatorId = context.getOperatorId();
        String operatorName = context.getOperatorName();
        String operatorRole = context.getOperatorRole();
        String operatorIp = context.getOperatorIp();

        log.info("执行生成申请文书规则：applyNo={},orderNo={}", applyNo, orderNo);

        XxgkApply apply = getCurrentApply(applyNo);
        XxgkProcOrder proc = getCurrentProcOrder(orderNo);
        generateAndStoreApplyPdf(apply, proc, operatorName);
        proc.setStartOaAt(new Date());
        proc.setProcStatus(ProcOrderStatusEnum.PROCESSING.getCode());
        updateProcOrder(proc, operatorName);

        triggerAggregation(applyNo);

        recordAuditLog(applyNo, orderNo, proc.getId(),
                StatusEventEnum.GENERATE_UPLOAD_PDF.getCode(),
                "生成申请文书",
                "办理单 TRANSFERRED→PROCESSING，已生成申请书PDF并存入附件",
                operatorId, operatorName, operatorRole, operatorIp);
        // 记录业务操作流水（办理端操作，需生成PDF文件）
        recordBizOper(applyNo, orderNo,
                StatusEventEnum.GENERATE_UPLOAD_PDF.getCode(),
                "PROCESS",
                ProcOrderStatusEnum.TRANSFERRED.getCode(), ProcOrderStatusEnum.PROCESSING.getCode(),
                operatorId, operatorName, "生成申请文书，已生成PDF并存入附件",
                1, "UPLOADED", 1);
    }

    /**
     * 生成申请书PDF并上传到统一存储，然后创建附件记录
     * 扩展：生成表单PDF后，读取营业执照/身份证照片，加水印后追加为新页
     */
    private void generateAndStoreApplyPdf(XxgkApply apply, XxgkProcOrder proc, String operatorName)
    {
        try
        {
            // 1. 生成申请书表单PDF
            byte[] pdfBytes = pdfService.generateApplyPdf(apply, proc);

            // ===== 已注释：按甲方要求 PDF 不再附带身份证/营业执照等证件图片 =====
            //   如需恢复，取消以下 3 行注释即可：
            //   List<byte[]> imageList = loadAndWatermarkImages(apply);
            //   if (!imageList.isEmpty()) pdfBytes = pdfService.appendImagesToPdf(pdfBytes, imageList);
            // =====

            // 2. 文件名格式：公开办字[年号]序列号.pdf
            String fileName = proc.getOaDocNo() + ".pdf";

            // 4. 上传到统一存储
            XxgkFileDto fileDto = storageService.uploadBytes(pdfBytes, fileName, "application/pdf");

            // 5. 创建附件记录并存入申请单附件表
            XxgkAttach attach = new XxgkAttach();
            attach.setApplyNo(apply.getApplyNo());
            attach.setOrderNo(proc.getOrderNo());
            // ★ 存储定位：根据 fileDto.storageType 决定填 LOCAL_PATH 还是 OBJECT_KEY
            String storageType = fileDto.getStorageType();
            attach.setStorageType(storageType);
            if (StorageTypeConstants.LOCAL.equals(storageType))
            {
                // 本地存储：LOCAL_PATH 有值，bucketId/objectKey/objectId 全 null
                attach.setLocalPath(fileDto.getLocalPath());
                attach.setBucketId(null);
                attach.setObjectKey(null);
                attach.setObjectId(null);
                // 预览 URL：Service 层不拼（没 ServerConfig），设 null
                // 前端走 /xxgk/attach/preview/{id} 接口统一预览（后端 writeFileToResponse 已支持本地分支）
                attach.setPreviewUrl(null);
            }
            else
            {
                // DCS 存储：bucketId/objectKey/objectId 有值，localPath null
                attach.setLocalPath(null);
                attach.setBucketId(fileDto.getBucketId());
                attach.setObjectKey(fileDto.getObjectKey());
                attach.setObjectId(fileDto.getObjectId());
                // DCS 预览 URL 实时签名，不存到 previewUrl
                attach.setPreviewUrl(null);
            }
            attach.setFileName(fileName);
            attach.setFileSize(fileDto.getFileSize());
            attach.setFileExt("pdf");
            attach.setContentType("application/pdf");
            attach.setAttachType("APPLY_PDF");
            attach.setAttachSource("SYSTEM");
            attach.setUploadStatus(1);
            // 申请书PDF 属内部生成的申请单副本，仅内网可见，不对外网申请人展示
            attach.setDisplayFlg(0);
            attach.setDownloadCount(0);
            attach.setDeletedFlg(0);
            attach.setCreateBy(operatorName);
            attachService.insertAttach(attach);

            log.info("申请书PDF已存入附件：applyNo={}, orderNo={}, fileName={}",
                    apply.getApplyNo(), proc.getOrderNo(), fileName);
        }
        catch (Exception e)
        {
            log.error("生成申请书PDF并存储失败：applyNo={}, orderNo={}",
                    apply.getApplyNo(), proc.getOrderNo(), e);
            throw new RuntimeException("生成申请文书失败：" + e.getMessage(), e);
        }
    }

    /**
     * 读取申请单关联的营业执照/身份证照片，加水印后返回
     * 企业申请：营业执照（ENT_LICENSE）
     * 个人申请：身份证正面（ID_CARD）+ 身份证背面（ID_CARD）
     *
     * ★ 下载逻辑：根据 attach.storageType 分支
     *   LOCAL：从 XXGK_ATTACH.LOCAL_PATH 拼磁盘路径，用 Files.readAllBytes 读
     *   DCS： 继续用 storageService.downloadBytes(objectId, objectKey)
     */
    private List<byte[]> loadAndWatermarkImages(XxgkApply apply)
    {
        List<byte[]> images = new ArrayList<>();
        String watermarkText = "禁止盗用";

        try
        {
            // 查询申请单下的营业执照/身份证照片附件
            XxgkAttach queryAttach = new XxgkAttach();
            queryAttach.setApplyNo(apply.getApplyNo());
            queryAttach.setDeletedFlg(0);
            List<XxgkAttach> attachList = attachService.selectAttachList(queryAttach);

            for (XxgkAttach attach : attachList)
            {
                String attachType = attach.getAttachType();
                // 只处理营业执照和身份证照片
                if (!"ENT_LICENSE".equals(attachType) && !"ID_CARD".equals(attachType))
                {
                    continue;
                }

                try
                {
                    // ★ 根据 storageType 决定下载方式
                    byte[] imageBytes;
                    String storageType = attach.getStorageType();

                    if (StorageTypeConstants.LOCAL.equals(storageType))
                    {
                        // 本地存储：LOCAL_PATH=/profile/upload/xxx.pdf → 拼磁盘路径
                        imageBytes = downloadFromLocal(attach.getLocalPath());
                    }
                    else
                    {
                        // DCS 存储（或 null 兜底）：用 objectId/objectKey
                        imageBytes = storageService.downloadBytes(attach.getObjectId(), attach.getObjectKey());
                    }

                    // 加水印
                    byte[] watermarked = pdfService.addWatermark(imageBytes, watermarkText);
                    images.add(watermarked);
                    log.debug("照片已加水印：attachType={}, fileName={}", attachType, attach.getFileName());
                }
                catch (Exception e)
                {
                    log.warn("读取/加水印照片失败，跳过：attachType={}, fileName={}", attachType, attach.getFileName(), e);
                }
            }
        }
        catch (Exception e)
        {
            log.warn("读取申请单照片附件失败，跳过照片追加", e);
        }

        return images;
    }

    /**
     * 从本地磁盘下载文件
     * XXGK_ATTACH.LOCAL_PATH 存的是 /profile/upload/... 格式
     * 拼上 系统配置类.getProfile() 拿到完整磁盘路径
     */
    private byte[] downloadFromLocal(String localPath) throws IOException
    {
        if (StringUtils.isEmpty(localPath))
        {
            throw new IOException("LOCAL_PATH 为空，无法下载本地文件");
        }
        String relativePath = localPath;
        // 去掉 /profile 前缀后拼 系统框架 profile 目录
        String prefix = Constants.RESOURCE_PREFIX;
        if (relativePath.startsWith(prefix))
        {
            relativePath = relativePath.substring(prefix.length());
        }
        Path filePath = Paths.get(SamrConfig.getProfile(), relativePath);
        if (!Files.exists(filePath))
        {
            throw new IOException("本地文件不存在：" + filePath);
        }
        return Files.readAllBytes(filePath);
    }
}
