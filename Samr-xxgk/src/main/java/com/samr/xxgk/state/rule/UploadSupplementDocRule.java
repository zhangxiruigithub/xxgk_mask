package com.samr.xxgk.state.rule;

import com.samr.xxgk.domain.XxgkApply;
import com.samr.xxgk.domain.XxgkProcOrder;
import com.samr.xxgk.enums.ApplyStatusEnum;
import com.samr.xxgk.enums.ProcOrderStatusEnum;
import com.samr.xxgk.enums.StatusEventEnum;
import com.samr.xxgk.enums.SuppStatusEnum;
import com.samr.xxgk.state.AbstractStateRule;
import com.samr.xxgk.state.TriggerContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Date;

@Slf4j
@Component
public class UploadSupplementDocRule extends AbstractStateRule
{
    /** 补正材料提交期限：补正通知书发出后15个工作日 */
    private static final int SUPP_SUBMIT_WORKDAYS = 15;

    @Override
    public String getEventCode()
    {
        return StatusEventEnum.UPLOAD_SUPPLEMENT_DOC.getCode();
    }

    /**
     * 触发条件（两场合，对应 F-04-047 补正主体前移至申请单）：
     *   场合1：orderNo 为空 + 申请单状态 ACCEPTED（受理后、分拨前，无办理单）→ 补正挂在申请单上
     *   场合2：orderNo 非空 + 办理单状态 TRANSFERRED/PROCESSING（分拨后）→ 补正挂在办理单上（原链路）
     * D4 全局一次守卫：申请单已有任何补正子状态则拒绝重复发起（throw 明确提示，而非返回 false 走通用报错）
     */
    @Override
    public boolean evaluate(TriggerContext context)
    {
        XxgkApply apply = getCurrentApply(context.getApplyNo());
        // D4：同一申请单全局只允许一次补正，已有补正记录不允许再发起
        if (apply != null && apply.getSuppStatus() != null && !apply.getSuppStatus().isEmpty())
        {
            throw new IllegalStateException("该申请单已存在补正记录，不允许重复发起补正");
        }

        String orderNo = context.getOrderNo();
        // 场合1：受理后分拨前，补正挂申请单
        if (orderNo == null || orderNo.isEmpty())
        {
            return apply != null
                    && ApplyStatusEnum.ACCEPTED.getCode().equals(apply.getApplyStatus());
        }
        // 场合2：分拨后，补正挂办理单（原逻辑，已验证）
        String currentProcStatus = getCurrentProcStatus(orderNo);
        return ProcOrderStatusEnum.TRANSFERRED.getCode().equals(currentProcStatus)
                || ProcOrderStatusEnum.PROCESSING.getCode().equals(currentProcStatus);
    }

    @Override
    public void execute(TriggerContext context)
    {
        String orderNo = context.getOrderNo();
        // 场合1（无办理单）走申请单级分支；场合2（有办理单）走原办理单级分支
        if (orderNo == null || orderNo.isEmpty())
        {
            executeForApply(context);
        }
        else
        {
            executeForProcOrder(context);
        }
    }

    /**
     * 场合2：分拨后补正通知书挂办理单（原逻辑，整体抽出，零行为变更）
     */
    private void executeForProcOrder(TriggerContext context)
    {
        String applyNo = context.getApplyNo();
        String orderNo = context.getOrderNo();
        String operatorId = context.getOperatorId();
        String operatorName = context.getOperatorName();
        String operatorRole = context.getOperatorRole();
        String operatorIp = context.getOperatorIp();

        log.info("执行上传补正通知书规则（办理单级）：applyNo={}, orderNo={}", applyNo, orderNo);

        // ★ 附件处理：软删孤儿 + 转正 valid temp 附件（从 extraParams 拿 attachIds）
        processOaAttachments(context);

        XxgkProcOrder proc = getCurrentProcOrder(orderNo);
        String beforeStatus = proc.getProcStatus();
        Date now = new Date();
        // 调用工作日历接口，计算补正材料提交截止时间（当前时间+15个工作日）
        Date suppSubmitDeadline = workCalendarService.calculateDeadlineByWorkdays(now, SUPP_SUBMIT_WORKDAYS);

        proc.setSuppFlag(1);
        proc.setSuppStatus(SuppStatusEnum.WAIT_SUPP.getCode());
        proc.setSuppNoticeAt(now);
        // 上传补正文书时默认已通知申请人（后续UI会增加通知勾选）
        proc.setSuppNotifyAt(now);
        proc.setSuppSubmitDeadline(suppSubmitDeadline);
        updateProcOrder(proc, operatorName);
        triggerAggregation(applyNo);
        log.info("上传补正通知书完成：applyNo={}, orderNo={}, suppNoticeAt={}, suppNotifyAt={}, suppSubmitDeadline(15个工作日)={}",
                applyNo, orderNo, now, now, suppSubmitDeadline);
        recordAuditLog(applyNo, orderNo, proc.getId(),
                StatusEventEnum.UPLOAD_SUPPLEMENT_DOC.getCode(),
                "上传补正通知书",
                "办理单SUPP_FLAG=1，SUPP_STATUS=WAIT_SUPP，SUPP_NOTICE_AT/SUPP_NOTIFY_AT=当前时间，补正提交截止时间=" + suppSubmitDeadline,
                operatorId, operatorName, operatorRole, operatorIp);
        // 记录业务操作流水（办理端操作，上传补正通知书文件）
        recordBizOper(applyNo, orderNo,
                StatusEventEnum.UPLOAD_SUPPLEMENT_DOC.getCode(),
                "PROCESS",
                beforeStatus, beforeStatus,
                operatorId, operatorName, "上传补正通知书",
                1, "UPLOADED", 1);
    }

    /**
     * 场合1：受理后分拨前补正通知书挂申请单（F-04-047 新增）
     * 直接写申请单补正子字段，不写办理单；附件转正只带 APPLY_NO（orderNo 为空 → ORDER_NO 留空）。
     * 此时无办理单，聚合会走"无办理单短路"，故不触发 triggerAggregation。
     */
    private void executeForApply(TriggerContext context)
    {
        String applyNo = context.getApplyNo();
        String operatorId = context.getOperatorId();
        String operatorName = context.getOperatorName();
        String operatorRole = context.getOperatorRole();
        String operatorIp = context.getOperatorIp();

        log.info("执行上传补正通知书规则（申请单级·分拨前）：applyNo={}", applyNo);

        // ★ 附件处理：orderNo 为空，转正只写 APPLY_NO，ORDER_NO 留空（全办理单共享）
        processOaAttachments(context);

        XxgkApply apply = getCurrentApply(applyNo);
        Date now = new Date();
        Date suppSubmitDeadline = workCalendarService.calculateDeadlineByWorkdays(now, SUPP_SUBMIT_WORKDAYS);

        apply.setHasSupp(1);
        apply.setSuppStatus(SuppStatusEnum.WAIT_SUPP.getCode());
        apply.setSuppNoticeAt(now);
        // 上传补正文书时默认已通知申请人（后续UI会增加通知勾选）
        apply.setSuppNotifyAt(now);
        apply.setSuppSubmitDeadline(suppSubmitDeadline);
        apply.setUpdateBy(operatorName);
        applyMapper.updateXxgkApply(apply);
        // 无办理单 → 聚合短路，此处不触发；申请单主状态保持 ACCEPTED，子状态视图派生出"待补正"
        log.info("申请单级补正通知书完成：applyNo={}, suppSubmitDeadline(15个工作日)={}", applyNo, suppSubmitDeadline);
        recordAuditLog(applyNo, null, null,
                StatusEventEnum.UPLOAD_SUPPLEMENT_DOC.getCode(),
                "上传补正通知书（分拨前·申请单级）",
                "申请单HAS_SUPP=1，SUPP_STATUS=WAIT_SUPP，SUPP_NOTICE_AT/SUPP_NOTIFY_AT=当前时间，补正提交截止时间=" + suppSubmitDeadline,
                operatorId, operatorName, operatorRole, operatorIp);
        // 主状态未变（ACCEPTED→ACCEPTED），子状态 WAIT_SUPP 由视图派生展示
        recordBizOper(applyNo, null,
                StatusEventEnum.UPLOAD_SUPPLEMENT_DOC.getCode(),
                "PROCESS",
                ApplyStatusEnum.ACCEPTED.getCode(), ApplyStatusEnum.ACCEPTED.getCode(),
                operatorId, operatorName, "分拨前发起补正通知（申请单级）",
                1, "UPLOADED", 1);
    }
}
