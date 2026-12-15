package com.samr.xxgk.state.rule;

import com.samr.xxgk.domain.XxgkApply;
import com.samr.xxgk.domain.XxgkProcOrder;
import com.samr.xxgk.enums.ProcOrderStatusEnum;
import com.samr.xxgk.enums.RevokeStatusEnum;
import com.samr.xxgk.enums.StatusEventEnum;
import com.samr.xxgk.state.AbstractStateRule;
import com.samr.xxgk.state.TriggerContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;

/**
 * 确认撤销规则（申请人确认撤销）
 * evaluate：申请单 revoked_status=NEGO_REVOKE 即可（不要求 orderNo）
 * execute：遍历申请单下所有办理单 → 全部置 REVOKED 终态 → triggerAggregation 聚合更新申请单状态
 * 职责分离：Rule 只管办理单，申请单状态由 triggerAggregation 内部 rebuildApplyAggregates 自动聚合
 */
@Slf4j
@Component
public class ConfirmRevokeRule extends AbstractStateRule
{
    @Override
    public String getEventCode()
    {
        return StatusEventEnum.CONFIRM_REVOKE.getCode();
    }

    @Override
    public boolean evaluate(TriggerContext context)
    {
        String applyNo = context.getApplyNo();
        if (applyNo == null)
        {
            return false;
        }
        XxgkApply apply = getCurrentApply(applyNo);
        return apply != null && RevokeStatusEnum.NEGO_REVOKE.getCode().equals(apply.getRevokedStatus());
    }

    @Override
    public void execute(TriggerContext context)
    {
        String applyNo = context.getApplyNo();
        String reason = context.getCloseReason();
        String operatorId = context.getOperatorId();
        String operatorName = context.getOperatorName();
        String operatorRole = context.getOperatorRole();
        String operatorIp = context.getOperatorIp();

        log.info("执行确认撤销规则（批量撤销所有办理单）：applyNo={}", applyNo);

        // ① 查所有办理单（不区分 NEGO_REVOKE，全部撤销）
        List<XxgkProcOrder> allOrders = procOrderMapper.selectByApplyNo(applyNo);

        // ② 遍历每个办理单 → 置 REVOKED 终态
        Date now = new Date();
        for (XxgkProcOrder proc : allOrders)
        {
            String beforeStatus = proc.getProcStatus();
            String orderNo = proc.getOrderNo();

            proc.setProcStatus(ProcOrderStatusEnum.REVOKED.getCode());
            proc.setRevokeFlag(1);
            proc.setRevokeStatus(RevokeStatusEnum.REVOKED.getCode());
            proc.setRevokeAt(now);
            proc.setRevokeConfirmAt(now);
            proc.setFinishedAt(now);
            if (reason != null && !reason.isEmpty())
            {
                proc.setRevokeReason(reason);
            }
            // overallStatus 由 updateProcOrder 自动派生为 REVOKED
            updateProcOrder(proc, operatorName);

            // 每个办理单记录业务操作流水
            recordBizOper(applyNo, orderNo,
                    StatusEventEnum.CONFIRM_REVOKE.getCode(),
                    "PROCESS",
                    beforeStatus, ProcOrderStatusEnum.REVOKED.getCode(),
                    operatorId, operatorName, "申请人确认撤销",
                operatorRole);
        }

        // ③ 聚合 → rebuildApplyAggregates 内部自动：
        //    aggregateWorstRevoke：全部 REVOKED → apply.revokedStatus=REVOKED
        //    calcApplyMainStatus：全部 REVOKED → apply.applyStatus=REVOKED
        triggerAggregation(applyNo);

        // ④ 审计日志（申请单级别）
        recordAuditLog(applyNo, null,
                StatusEventEnum.CONFIRM_REVOKE.getCode(),
                "申请人确认撤销",
                "申请单下全部办理单置为REVOKED终态，聚合后申请单applyStatus=REVOKED",
                operatorId, operatorName, operatorRole, operatorIp);
    }
}
