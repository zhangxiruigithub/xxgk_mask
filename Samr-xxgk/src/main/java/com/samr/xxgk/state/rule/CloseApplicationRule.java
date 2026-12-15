package com.samr.xxgk.state.rule;

import com.samr.xxgk.domain.XxgkApply;
import com.samr.xxgk.domain.XxgkProcOrder;
import com.samr.xxgk.enums.ApplyStatusEnum;
import com.samr.xxgk.enums.ProcOrderStatusEnum;
import com.samr.xxgk.enums.StatusEventEnum;
import com.samr.xxgk.state.AbstractStateRule;
import com.samr.xxgk.state.TriggerContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;

@Slf4j
@Component
public class CloseApplicationRule extends AbstractStateRule
{
    @Override
    public String getEventCode()
    {
        return StatusEventEnum.CLOSE_APPLICATION.getCode();
    }

    @Override
    public boolean evaluate(TriggerContext context)
    {
        String applyNo = context.getApplyNo();
        if (applyNo == null) {
            return false;
        }
        String applyStatus = getCurrentApplyStatus(applyNo);
        if (applyStatus == null) {
            return false;
        }
        // updated by zhangxl on 20261109 补 FINISHED：已办结（内网最终态）与已答复同为不可关闭终态，
        // 防止恢复启用关闭分支后已办结申请被人工关闭
        return !ApplyStatusEnum.ANSWERED.getCode().equals(applyStatus)
                && !ApplyStatusEnum.REVOKED.getCode().equals(applyStatus)
                && !ApplyStatusEnum.FINISHED.getCode().equals(applyStatus)
                && !ApplyStatusEnum.CLOSED.getCode().equals(applyStatus);
    }

    @Override
    public void execute(TriggerContext context)
    {
        String applyNo = context.getApplyNo();
        String operatorId = context.getOperatorId();
        String operatorName = context.getOperatorName();
        String operatorRole = context.getOperatorRole();
        String operatorIp = context.getOperatorIp();
        String closeReason = context.getCloseReason();

        if (closeReason == null || closeReason.trim().isEmpty()) {
            throw new IllegalArgumentException("关闭原因不能为空");
        }

        log.info("执行关闭申请规则：applyNo={}, closeReason={}", applyNo, closeReason);

        String beforeStatus = getCurrentApplyStatus(applyNo);
        List<XxgkProcOrder> allProcOrders = procOrderMapper.selectByApplyNo(applyNo);
        int closedCount = 0;
        if (allProcOrders != null && !allProcOrders.isEmpty()) {
            for (XxgkProcOrder proc : allProcOrders) {
                String procStatus = proc.getProcStatus();
                if (ProcOrderStatusEnum.FINISHED.getCode().equals(procStatus)
                        || ProcOrderStatusEnum.ANSWERED.getCode().equals(procStatus)
                        || ProcOrderStatusEnum.REVOKED.getCode().equals(procStatus)) {
                    continue;
                }
                proc.setProcStatus(ProcOrderStatusEnum.FINISHED.getCode());
                proc.setFinishedAt(new Date());
                proc.setRemark(closeReason);
                updateProcOrder(proc, operatorName);
                closedCount++;
            }
        }

        XxgkApply apply = getCurrentApply(applyNo);
        apply.setApplyStatus(ApplyStatusEnum.CLOSED.getCode());
        apply.setCloseReason(closeReason);
        apply.setCloseAt(new Date());
        apply.setCloseBy(operatorName);
        apply.setUpdateBy(operatorName);
        applyMapper.updateXxgkApply(apply);

        triggerAggregation(applyNo);

        recordAuditLog(applyNo, null,
                StatusEventEnum.CLOSE_APPLICATION.getCode(),
                "关闭申请",
                "关闭原因=" + closeReason + "，共" + closedCount + "条未完成办理单被置FINISHED",
                operatorId, operatorName, operatorRole,operatorIp );
        // 记录业务操作流水（申请端操作，无办理单）
        recordBizOper(applyNo, null,
                StatusEventEnum.CLOSE_APPLICATION.getCode(),
                "APPLY",
                beforeStatus, ApplyStatusEnum.CLOSED.getCode(),
                operatorId, operatorName, "关闭申请：" + closeReason,
                operatorRole);
    }
}
