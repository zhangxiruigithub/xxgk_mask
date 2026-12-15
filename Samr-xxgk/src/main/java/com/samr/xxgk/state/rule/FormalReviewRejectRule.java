package com.samr.xxgk.state.rule;

import com.samr.xxgk.domain.XxgkApply;
import com.samr.xxgk.enums.ApplyStatusEnum;
import com.samr.xxgk.enums.StatusEventEnum;
import com.samr.xxgk.state.AbstractStateRule;
import com.samr.xxgk.state.TriggerContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class FormalReviewRejectRule extends AbstractStateRule
{
    @Override
    public String getEventCode()
    {
        return StatusEventEnum.FORMAL_REVIEW_REJECT.getCode();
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
        String rejectReason = context.getRejectReason();

        log.info("执行形式审查驳回规则：applyNo={}, 驳回原因={}", applyNo, rejectReason);

        String beforeStatus = ApplyStatusEnum.SUBMITTED.getCode();
        String afterStatus = ApplyStatusEnum.NEED_MODIFY.getCode();

        // 同步更新申请状态 + 形式审查驳回备注（写入 XXGK_APPLY.FORM_VIEW_REMARK，专供外网展示）
        XxgkApply apply = applyMapper.selectXxgkApplyByApplyNo(applyNo);
        apply.setApplyStatus(afterStatus);
        apply.setFormViewRemark(rejectReason);
        apply.setUpdateBy(operatorName);
        applyMapper.updateXxgkApply(apply);

        recordAuditLog(applyNo, null,
                StatusEventEnum.FORMAL_REVIEW_REJECT.getCode(),
                "形式审查驳回",
                "修改前状态=SUBMITTED，修改后状态=NEED_MODIFY，驳回原因=" + rejectReason,
                operatorId, operatorName, operatorRole, operatorIp);
        // 记录业务操作流水（申请端操作，无办理单）
        recordBizOper(applyNo, null,
                StatusEventEnum.FORMAL_REVIEW_REJECT.getCode(),
                "APPLY",
                beforeStatus, afterStatus,
                operatorId, operatorName,
                "形式审查驳回：" + (rejectReason != null ? rejectReason : ""),
                operatorRole);
    }
}
