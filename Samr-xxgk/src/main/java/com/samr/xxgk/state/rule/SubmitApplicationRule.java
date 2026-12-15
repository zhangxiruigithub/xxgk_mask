package com.samr.xxgk.state.rule;

import com.samr.xxgk.domain.XxgkApply;
import com.samr.xxgk.enums.ApplySourceEnum;
import com.samr.xxgk.enums.ApplyStatusEnum;
import com.samr.xxgk.enums.StatusEventEnum;
import com.samr.xxgk.state.AbstractStateRule;
import com.samr.xxgk.state.TriggerContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Date;

@Slf4j
@Component
public class SubmitApplicationRule extends AbstractStateRule
{
    @Override
    public String getEventCode()
    {
        return StatusEventEnum.SUBMIT_APPLICATION.getCode();
    }

    @Override
    public boolean evaluate(TriggerContext context)
    {
        String applyNo = context.getApplyNo();
        String currentStatus = getCurrentApplyStatus(applyNo);
        return ApplyStatusEnum.DRAFT.getCode().equals(currentStatus)
                || ApplyStatusEnum.INPUT.getCode().equals(currentStatus)
                || ApplyStatusEnum.NEED_MODIFY.getCode().equals(currentStatus);
    }

    /**
     *
     * @param context 触发上下文
     */
    @Override
    public void execute(TriggerContext context)
    {
        String applyNo = context.getApplyNo();
        String operatorId = context.getOperatorId();
        String operatorName = context.getOperatorName();
        String operatorRole = context.getOperatorRole();
        String operatorIp = context.getOperatorIp();

        log.info("执行提交申请规则：applyNo={}", applyNo);

        String beforeStatus = getCurrentApplyStatus(applyNo);

        // 清空形式审查驳回原因（NEED_MODIFY 重新提交时清空，DRAFT/INPUT 时为空操作）
        XxgkApply apply = getCurrentApply(applyNo);

        // 兜底：邮寄/窗口渠道 receiveAt 为空时，用 applyAt（或当前时间）自动补，避免后续形式审查被挡
        boolean isMailOrWindow = ApplySourceEnum.WINDOW.getCode().equals(apply.getApplySource())
                || ApplySourceEnum.MAIL.getCode().equals(apply.getApplySource());
        if (isMailOrWindow && apply.getReceiveAt() == null)
        {
            Date fallback = apply.getApplyAt() != null ? apply.getApplyAt() : new Date();
            apply.setReceiveAt(fallback);
            apply.setReceiveFlag(1);
            apply.setReceiveUser(operatorName);
            log.info("SUBMIT_APPLICATION 兜底补 receiveAt：applyNo={}, receiveAt={}, receiveUser={}",
                    applyNo, fallback, operatorName);
        }

        apply.setApplyStatus(ApplyStatusEnum.SUBMITTED.getCode());
        apply.setApplyAt(new Date());
        apply.setFormViewRemark("");
        apply.setUpdateBy(operatorName);
        applyMapper.updateXxgkApply(apply);

        triggerAggregation(applyNo);
        recordAuditLog(applyNo, null,
                StatusEventEnum.SUBMIT_APPLICATION.getCode(),
                "提交申请",
                "修改前状态=" + beforeStatus + "，修改后状态=SUBMITTED",
                operatorId, operatorName, operatorRole, operatorIp);
        // 记录业务操作流水（申请端操作，无办理单）
        recordBizOper(applyNo, null,
                StatusEventEnum.SUBMIT_APPLICATION.getCode(),
                "APPLY",
                beforeStatus, ApplyStatusEnum.SUBMITTED.getCode(),
                operatorId, operatorName, "提交申请",
                operatorRole);
    }
}
