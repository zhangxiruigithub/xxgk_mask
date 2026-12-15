package com.samr.xxgk.dto;

import lombok.Data;

/**
 * @author zhang
 * @since 2026/5/15 09:54
 */

@Data
public class OaApprovalCallbackDto {


    /** OA流程编号 */
    private String workflowNo;

    /** 业务系统申请编号 */
    private String applicationNo;

    /** 签批结果：AGREE-同意，REJECT-拒绝 */
    private String approvalResult;

    /** 签批意见 */
    private String approvalComment;

    /** 答复书文件URL（如果OA生成了答复书） */
    private String replyFileUrl;

    /** 签批完成时间 */
    private String completeTime;

    /** 回调签名（用于验证回调的合法性） */
    private String sign;
}
