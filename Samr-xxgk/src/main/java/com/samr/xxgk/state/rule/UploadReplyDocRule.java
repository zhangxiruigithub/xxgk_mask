package com.samr.xxgk.state.rule;

import com.samr.xxgk.domain.XxgkProcOrder;
import com.samr.xxgk.enums.ConsultStatusEnum;
import com.samr.xxgk.enums.ProcOrderStatusEnum;
import com.samr.xxgk.enums.StatusEventEnum;
import com.samr.xxgk.state.AbstractStateRule;
import com.samr.xxgk.state.TriggerContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Date;

@Slf4j
@Component
public class UploadReplyDocRule extends AbstractStateRule
{
    @Override
    public String getEventCode()
    {
        return StatusEventEnum.UPLOAD_REPLY_DOC.getCode();
    }

    @Override
    public boolean evaluate(TriggerContext context)
    {
        String orderNo = context.getOrderNo();
        if (orderNo == null) {
            return false;
        }
        String currentProcStatus = getCurrentProcStatus(orderNo);
        return ProcOrderStatusEnum.TRANSFERRED.getCode().equals(currentProcStatus)
                || ProcOrderStatusEnum.PROCESSING.getCode().equals(currentProcStatus);
    }

    @Override
    public void execute(TriggerContext context)
    {
        String applyNo = context.getApplyNo();
        String orderNo = context.getOrderNo();
        String operatorId = context.getOperatorId();
        String operatorName = context.getOperatorName();
        String operatorRole = context.getOperatorRole();
        String operatorIp = context.getOperatorIp();

        log.info("执行上传答复书规则：applyNo={}, orderNo={}", applyNo, orderNo);

        // ★ 附件处理：软删孤儿 + 转正 valid temp 附件（从 extraParams 拿 attachIds）
        processOaAttachments(context);

        XxgkProcOrder proc = getCurrentProcOrder(orderNo);
        String beforeStatus = proc.getProcStatus();
        proc.setProcStatus(ProcOrderStatusEnum.ANSWERED.getCode());
        proc.setAnswerFlag(1);
        proc.setAnswerAt(new Date());

        // 征询闭环：上传答复书意味着征询意见已纳入答复
        // 若之前存在征询（CONSULTING 或 CONSULT_OVERDUE），自动标记为已答复
        if (proc.getConsultFlag() != null && proc.getConsultFlag() == 1) {
            String cs = proc.getConsultStatus();
            if (ConsultStatusEnum.CONSULTING.getCode().equals(cs)
                    || ConsultStatusEnum.CONSULT_OVERDUE.getCode().equals(cs)) {
                proc.setConsultStatus(ConsultStatusEnum.CONSULT_REPLIED.getCode());
                // 征询回复时间 = 答复时间（同一事务同一时间戳）
                proc.setConsultReplyAt(proc.getAnswerAt());
                log.info("征询闭环：orderNo={}, consultStatus→CONSULT_REPLIED, consultReplyAt={}",
                        orderNo, proc.getConsultReplyAt());
            }
        }

        updateProcOrder(proc, operatorName);
        triggerAggregation(applyNo);
        recordAuditLog(applyNo, orderNo, proc.getId(),
                StatusEventEnum.UPLOAD_REPLY_DOC.getCode(),
                "上传答复书",
                "办理单PROC_STATUS=ANSWERED，ANSWER_FLAG=1，答复时间已记录",
                operatorId, operatorName, operatorRole, operatorIp);
        // 记录业务操作流水（办理端操作，需上传答复书文件）
        recordBizOper(applyNo, orderNo,
                StatusEventEnum.UPLOAD_REPLY_DOC.getCode(),
                "PROCESS",
                beforeStatus, ProcOrderStatusEnum.ANSWERED.getCode(),
                operatorId, operatorName, "上传答复书",
                1, "UPLOADED", 1);
    }
}
