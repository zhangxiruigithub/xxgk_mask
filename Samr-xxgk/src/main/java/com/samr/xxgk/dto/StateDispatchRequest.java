package com.samr.xxgk.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import java.util.Map;

/**
 * 状态机操作请求 DTO
 * 前端按钮点击 → /xxgk/state/dispatch 入口传此对象
 *
 * @author samr
 */
@Data
public class StateDispatchRequest
{
    /**
     * 必填：事件码，须与 StatusEventEnum.code 一致（原 xxgk_oper_display 操作字典已删除，不再作为事件码来源）
     */
    @NotBlank(message = "事件码eventCode不能为空")
    private String eventCode;

    @NotBlank(message = "申请单号applyNo不能为空")
    private String applyNo;

    /** 办理单号(只在针对单张办理单操作时填) */
    private String orderNo;

    /** 形式审查驳回原因(事件FORMAL_REVIEW_REJECT时必填) */
    private String rejectReason;

    /** 关闭申请原因(CLOSE_APPLICATION/CONTACT_REVOKE协商撤销时必填) */
    private String closeReason;

    /** 备注内容(人工干预MANUAL_ADJUST时必须填写变更原因说明) */
    private String remarkContent;

    /** 公开文书号(办结归档FINISH_ARCHIVE可选，仅拼入审计日志/BizOper 文本，不落库) */
    private String publicDocNo;

    /**
     * 扩展参数（Rule需要的特殊字段走这里传）
     * Key说明：
     *   "procOrders"             → List<XxgkProcOrder> TransferOaRule分拨到多个司局时的办理单集合
     *   "orderNos"               → List<String> GenerateUploadPdfRule/FinishArchiveRule 操作多张办理单时的单号集合
     *   "targetApplyStatus"      → String ManualAdjust: 管理员直接改 APPLY_STATUS
     *   "targetProcOrders"       → Map<String,String> ManualAdjust: {orderNo -> targetProcStatus}
     *   "targetPriority"         → String ManualAdjust: 直接改 PROC_PRIORITY
     *   "targetDeadlineAt"       → java.util.Date ManualAdjust: 改 DEADLINE_AT
     *   "applyRemark"            → String ManualAdjust: 改申请表 REMARK
     */
    private Map<String, Object> extraParams;
}
