package com.samr.xxgk.state.rule;

import com.samr.xxgk.domain.XxgkProcOrder;
import com.samr.xxgk.enums.ProcOrderStatusEnum;
import com.samr.xxgk.enums.RevokeStatusEnum;
import com.samr.xxgk.enums.StatusEventEnum;
import com.samr.xxgk.state.AbstractStateRule;
import com.samr.xxgk.state.TriggerContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Date;

@Slf4j
@Component
public class ContactRevokeRule extends AbstractStateRule
{
    @Override
    public String getEventCode()
    {
        return StatusEventEnum.CONTACT_REVOKE.getCode();
    }

    @Override
    public boolean evaluate(TriggerContext context)
    {
        String orderNo = context.getOrderNo();
        if (orderNo == null) {
            return false;
        }
        String procStatus = getCurrentProcStatus(orderNo);
        return ProcOrderStatusEnum.TRANSFERRED.getCode().equals(procStatus)
                || ProcOrderStatusEnum.PROCESSING.getCode().equals(procStatus);
    }

    @Override
    public void execute(TriggerContext context)
    {
        String applyNo = context.getApplyNo();
        String orderNo = context.getOrderNo();
        String operatorId = context.getOperatorId();
        String operatorName = context.getOperatorName();
        String operatorRole = context.getOperatorRole();
        String closeReason = context.getCloseReason();
        String operatorIp = context.getOperatorIp();

        log.info("执行联系撤销规则：applyNo={}, orderNo={}", applyNo, orderNo);

        XxgkProcOrder proc = getCurrentProcOrder(orderNo);
        String beforeStatus = proc.getProcStatus();
        proc.setRevokeFlag(1);
        proc.setRevokeStatus(RevokeStatusEnum.NEGO_REVOKE.getCode());
        proc.setRevokeApplyAt(new Date());
        // 支持状态维护对话框传入的 remark（closeReason 为 null 时兜底）
        String reason = (closeReason != null && !closeReason.trim().isEmpty())
                ? closeReason
                : (context.getRemarkContent() != null ? context.getRemarkContent() : "");
        proc.setRevokeReason(reason);
        // 不设置 procStatus，保持原 PROCESSING/TRANSFERRED
        // overallStatus 将由 updateProcOrder 自动派生为 NEGO_REVOKE（撤销子状态优先）
        updateProcOrder(proc, operatorName);
        triggerAggregation(applyNo);
        recordAuditLog(applyNo, orderNo, proc.getId(),
                StatusEventEnum.CONTACT_REVOKE.getCode(),
                "办件员联系申请人协商撤销",
                "撤销协商中，办理单REVOKE_STATUS=NEGO_REVOKE",
                operatorId, operatorName, operatorRole, operatorIp);
        // 记录业务操作流水（办理端操作，协商撤销）
        recordBizOper(applyNo, orderNo,
                StatusEventEnum.CONTACT_REVOKE.getCode(),
                "PROCESS",
                beforeStatus, RevokeStatusEnum.NEGO_REVOKE.getCode(),
                operatorId, operatorName, "协商撤销：" + (closeReason != null ? closeReason : ""),
                operatorRole);
    }
}
