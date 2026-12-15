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
public class UploadConsultDocRule extends AbstractStateRule
{
    @Override
    public String getEventCode()
    {
        return StatusEventEnum.UPLOAD_CONSULT_DOC.getCode();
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

        log.info("执行发出征询函规则：applyNo={}, orderNo={}", applyNo, orderNo);

        // ★ 附件处理：软删孤儿 + 转正 valid temp 附件（从 extraParams 拿 attachIds）
        processOaAttachments(context);

        XxgkProcOrder proc = getCurrentProcOrder(orderNo);
        String beforeStatus = proc.getProcStatus();
        proc.setConsultFlag(1);
        proc.setConsultStatus(ConsultStatusEnum.CONSULTING.getCode());
        proc.setConsultStartAt(new Date());
        updateProcOrder(proc, operatorName);
        triggerAggregation(applyNo);
        recordAuditLog(applyNo, orderNo, proc.getId(),
                StatusEventEnum.UPLOAD_CONSULT_DOC.getCode(),
                "发出征询函",
                "办理单CONSULT_FLAG=1，CONSULT_STATUS=CONSULTING，征询开始时间已记录",
                operatorId, operatorName, operatorRole, operatorIp);
        // 记录业务操作流水（办理端操作，上传征询函文件）
        recordBizOper(applyNo, orderNo,
                StatusEventEnum.UPLOAD_CONSULT_DOC.getCode(),
                "PROCESS",
                beforeStatus, ConsultStatusEnum.CONSULTING.getCode(),
                operatorId, operatorName, "发出征询函",
                1, "UPLOADED", 1);
    }
}
