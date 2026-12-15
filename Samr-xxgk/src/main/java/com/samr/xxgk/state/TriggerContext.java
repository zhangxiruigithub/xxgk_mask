package com.samr.xxgk.state;

import lombok.Data;

import java.util.Map;

/**
 * 状态机触发上下文（唯一参数载体）
 *
 * 使用规则：
 *   - applyNo / operatorId / operatorName / operatorRole  每个事件必传
 *   - orderNo  办理单层级事件（TRANSFER_OA / UPLOAD_REPLY_DOC / MANUAL_ADJUST 等）必传
 *   - rejectReason  FORMAL_REVIEW_REJECT 必传
 *   - closeReason  CONTACT_REVOKE / CONFIRM_REVOKE / CLOSE_APPLICATION 必传
 *   - remarkContent  MANUAL_ADJUST 必传
 *   - publicDocNo  FINISH_ARCHIVE 可选（仅拼入审计日志/BizOper 文本，不落库）
 *   - extraParams  OA 文书类事件批量传附件元数据（validAttachIds / deletedAttachIds）
 *
 * @author samr
 */
@Data
public class TriggerContext
{
    /** 申请编号（所有事件必传） */
    private String applyNo;

    /** 办理单编号（办理单层级事件必传，申请层级事件传 null） */
    private String orderNo;

    /** 操作IP地址 */
    private String operatorIp;

    /** 操作人ID（所有事件必传，用于审计日志 + BizOper.operUserId） */
    private String operatorId;

    /** 操作人姓名（所有事件必传，用于审计日志 + BizOper.operUserName） */
    private String operatorName;

    /** 操作人角色（所有事件必传，ADMIN-内网 / APPLICANT-外网，决定 auditLog.displayFlg + bizOper.displayFlg） */
    private String operatorRole;

    /** 驳回原因（FORMAL_REVIEW_REJECT 事件必填，写入 BizOper.remark） */
    private String rejectReason;

    /** 关闭/撤销原因（CONTACT_REVOKE / CONFIRM_REVOKE / CLOSE_APPLICATION 事件必填，写入 BizOper.remark） */
    private String closeReason;

    /** 备注内容（MANUAL_ADJUST 事件必填，ContactRevokeRule 也会读取作为协商撤销说明，写入 BizOper.remark） */
    private String remarkContent;

    /** 公开文书号（FINISH_ARCHIVE 事件可选，仅拼入审计日志/BizOper 文本，不落库） */
    private String publicDocNo;

    /**
     * 附加参数（万能 Map，用于跨阶段传递灵活数据）
     *
     * 已约定的 key：
     *   - validAttachIds    List<Long>  OA 文书转正的 temp attach ID 列表（TransferOaRule / UploadXxxDocRule / ManualAdjustRule）
     *   - deletedAttachIds  List<Long>  OA 文书软删的 temp attach ID 列表
     *   - newProcStatus     String      ManualAdjustRule 人工干预时传入的新办理单状态
     *   - newOverallStatus  String      ManualAdjustRule 人工干预时传入的新综合状态
     */
    private Map<String, Object> extraParams;
}
