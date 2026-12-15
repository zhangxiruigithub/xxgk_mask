package com.samr.xxgk.state.rule;

import com.samr.xxgk.domain.XxgkProcOrder;
import com.samr.xxgk.enums.ProcOrderStatusEnum;
import com.samr.xxgk.enums.StatusEventEnum;
import com.samr.xxgk.state.AbstractStateRule;
import com.samr.xxgk.state.TriggerContext;
import com.samr.common.utils.StringUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class FinishArchiveRule extends AbstractStateRule
{
    @Override
    public String getEventCode()
    {
        return StatusEventEnum.FINISH_ARCHIVE.getCode();
    }

    @Override
    @SuppressWarnings("unchecked")
    public boolean evaluate(TriggerContext context)
    {
        Map<String, Object> extraParams = context.getExtraParams();
        if (extraParams == null) {
            return false;
        }
        List<String> orderNos = (List<String>) extraParams.get("orderNos");
        if (orderNos == null || orderNos.isEmpty()) {
            return false;
        }
        // 仅已答复(ANSWERED)或已撤销(REVOKED)的办理单允许办结归档
        for (String orderNo : orderNos) {
            String procStatus = getCurrentProcStatus(orderNo);
            if (!ProcOrderStatusEnum.ANSWERED.getCode().equals(procStatus)
                    && !ProcOrderStatusEnum.REVOKED.getCode().equals(procStatus)) {
                return false;
            }
        }
        return true;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(TriggerContext context)
    {
        String applyNo = context.getApplyNo();
        String operatorId = context.getOperatorId();
        String operatorName = context.getOperatorName();
        String operatorRole = context.getOperatorRole();
        String publicDocNo = context.getPublicDocNo();
        String operatorIp = context.getOperatorIp();
        Map<String, Object> extraParams = context.getExtraParams();

        log.info("执行办结归档规则：applyNo={}", applyNo);

        // 答复分类（一级/二级）、邮寄单号，从 extraParams 读取
        String answerCategory = extraParams.get("answerCategory") == null
                ? null : String.valueOf(extraParams.get("answerCategory"));
        String answerSubCategory = extraParams.get("answerSubCategory") == null
                ? null : String.valueOf(extraParams.get("answerSubCategory"));
        // 邮寄单号：办结时答复获取方式=MAIL 才填；前端传了就写入，不覆盖 null
        String mailNo = extraParams.get("mailNo") == null
                ? null : String.valueOf(extraParams.get("mailNo"));

        List<String> orderNos = (List<String>) extraParams.get("orderNos");
        int updatedCount = 0;
        if (orderNos != null && !orderNos.isEmpty()) {
            for (String orderNo : orderNos) {
                XxgkProcOrder proc = getCurrentProcOrder(orderNo);
                if (proc == null) {
                    log.warn("办结归档跳过办理单：orderNo={}, 办理单不存在", orderNo);
                    continue;
                }
                String fromStatus = proc.getProcStatus();
                if (!ProcOrderStatusEnum.ANSWERED.getCode().equals(fromStatus)
                        && !ProcOrderStatusEnum.REVOKED.getCode().equals(fromStatus)) {
                    log.warn("办结归档跳过办理单：orderNo={}, 当前状态非ANSWERED/REVOKED", orderNo);
                    continue;
                }
                proc.setProcStatus(ProcOrderStatusEnum.FINISHED.getCode());
                proc.setFinishedAt(new Date());
                // 录入答复分类字段（仅在有值时写入）
                if (StringUtils.isNotEmpty(answerCategory)) {
                    proc.setAnswerCategory(answerCategory);
                }
                if (StringUtils.isNotEmpty(answerSubCategory)) {
                    proc.setAnswerSubCategory(answerSubCategory);
                }
                // 邮寄单号：仅 MAIL 方式填写，前端没传就不覆盖（保持原有值）
                if (StringUtils.isNotEmpty(mailNo)) {
                    proc.setMailNo(mailNo);
                }
                updateProcOrder(proc, operatorName);
                updatedCount++;
            }
        }

        triggerAggregation(applyNo);

        recordAuditLog(applyNo, null,
                StatusEventEnum.FINISH_ARCHIVE.getCode(),
                "办结归档",
                "办结归档，" + updatedCount + "条办理单→FINISHED，公开文书号=" + publicDocNo
                        + (StringUtils.isNotEmpty(answerCategory) ? "，答复分类=" + answerCategory : "")
                        + (StringUtils.isNotEmpty(answerSubCategory) ? "，答复子分类=" + answerSubCategory : ""),
                operatorId, operatorName, operatorRole, operatorIp);
        // 记录业务操作流水（办理端操作，办结归档）
        recordBizOper(applyNo, null,
                StatusEventEnum.FINISH_ARCHIVE.getCode(),
                "PROCESS",
                ProcOrderStatusEnum.ANSWERED.getCode(), ProcOrderStatusEnum.FINISHED.getCode(),
                operatorId, operatorName, "办结归档，" + updatedCount + "条办理单，公开文书号=" + publicDocNo,
                operatorRole);
    }
}
