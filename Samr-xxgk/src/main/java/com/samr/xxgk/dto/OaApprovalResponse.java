package com.samr.xxgk.dto;

import lombok.Data;

/**
 * @author zhang
 * @since 2026/5/15 09:54
 */

@Data
public class OaApprovalResponse {

    /** 状态码：200-成功 */
    private Integer code;

    /** 提示信息 */
    private String message;

    /** OA系统流程编号 */
    private String workflowNo;

    /** OA流程实例ID */
    private String processInstanceId;

    public boolean isSuccess() {
        return code != null && code == 200;
    }
}
