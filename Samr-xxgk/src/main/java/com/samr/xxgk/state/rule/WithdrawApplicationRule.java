package com.samr.xxgk.state.rule;

import com.samr.xxgk.enums.ApplyStatusEnum;
import com.samr.xxgk.enums.RevokeStatusEnum;
import com.samr.xxgk.enums.StatusEventEnum;
import com.samr.xxgk.state.AbstractStateRule;
import com.samr.xxgk.state.TriggerContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class WithdrawApplicationRule extends AbstractStateRule
{
    @Override
    public String getEventCode()
    {
        return StatusEventEnum.WITHDRAW_APPLICATION.getCode();
    }

    @Override
    public boolean evaluate(TriggerContext context)
    {
        String applyNo = context.getApplyNo();
        String currentStatus = getCurrentApplyStatus(applyNo);
        return ApplyStatusEnum.SUBMITTED.getCode().equals(currentStatus);
    }

    @Override
    public void execute(TriggerContext context)
    {
        String applyNo = context.getApplyNo();
        String operatorId = context.getOperatorId();
        String operatorName = context.getOperatorName();
        String operatorRole = context.getOperatorRole();
        String operatorIp = context.getOperatorIp();

        log.info("执行撤回申请规则：applyNo={}", applyNo);

        String beforeStatus = getCurrentApplyStatus(applyNo);
        updateApplyStatus(applyNo, ApplyStatusEnum.DRAFT.getCode(), operatorId, operatorName);
        triggerAggregation(applyNo);
        // 聚合会按办理单推导 revokedStatus（受理前无办理单→置空），此处显式回填"已撤销"标记以保留原语义
        applyMapper.updateRevokedStatusByApplyNo(applyNo, RevokeStatusEnum.REVOKED.getCode(), operatorName);
        recordAuditLog(applyNo, null,
                "WITHDRAW_APPLICATION",
                "撤回申请",
                "修改前状态=SUBMITTED，修改后状态=DRAFT",
                operatorId, operatorName, operatorRole,operatorIp);
        // 记录业务操作流水（申请端操作，无办理单）
        recordBizOper(applyNo, null,
                StatusEventEnum.WITHDRAW_APPLICATION.getCode(),
                "APPLY",
                beforeStatus, ApplyStatusEnum.DRAFT.getCode(),
                operatorId, operatorName, "撤回申请",
                operatorRole);
    }
}
