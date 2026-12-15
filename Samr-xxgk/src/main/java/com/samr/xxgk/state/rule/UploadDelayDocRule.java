package com.samr.xxgk.state.rule;

import com.samr.common.exception.ServiceException;
import com.samr.common.utils.DateUtils;
import com.samr.xxgk.domain.XxgkProcOrder;
import com.samr.xxgk.enums.ProcOrderStatusEnum;
import com.samr.xxgk.enums.StatusEventEnum;
import com.samr.xxgk.state.AbstractStateRule;
import com.samr.xxgk.state.TriggerContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.Map;

/**
 * 上传延期告知书规则
 *
 * 业务规则：
 *   D1：以办理单原 deadlineAt 为起点 + N 个工作日 → 新 deadlineAt
 *   D2：extendStatus 写 'EXTENDED'（暂不引入字典，后续可替换）
 *   D3：一个办理单只能发一次延期（extendFlag==1 时再次触发 evaluate 返回 false）
 *   D4：不存在多次延期（D3 保证）
 *   D5：延期计算起点为"原 deadlineAt 当天"（calculateDeadlineByWorkdays SQL：CALENDAR_DATE >= TRUNC(startDate)，正好匹配）
 */
@Slf4j
@Component
public class UploadDelayDocRule extends AbstractStateRule
{
    @Override
    public String getEventCode()
    {
        return StatusEventEnum.UPLOAD_DELAY_DOC.getCode();
    }

    @Override
    public boolean evaluate(TriggerContext context)
    {
        String orderNo = context.getOrderNo();
        if (orderNo == null) {
            return false;
        }
        String currentProcStatus = getCurrentProcStatus(orderNo);
        if (!(ProcOrderStatusEnum.TRANSFERRED.getCode().equals(currentProcStatus)
                || ProcOrderStatusEnum.PROCESSING.getCode().equals(currentProcStatus))) {
            return false;
        }
        // D3：一个办理单只能发一次延期（已延期 extendFlag==1 不允许再触发）
        XxgkProcOrder proc = getCurrentProcOrder(orderNo);
        if (proc != null && proc.getExtendFlag() != null && proc.getExtendFlag() == 1) {
            log.warn("UploadDelayDocRule evaluate 拒绝：办理单 {} 已发过延期通知，extendFlag=1，单次延期限制", orderNo);
            return false;
        }
        return true;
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
        Map<String, Object> extra = context.getExtraParams();

        // ===== 1. 读取前端传入的延期工作日数 delayWorkdays =====
        Integer delayWorkdays = parseDelayWorkdays(extra);
        if (delayWorkdays == null || delayWorkdays <= 0) {
            throw new ServiceException("延期工作日数不能为空且必须大于 0");
        }

        XxgkProcOrder proc = getCurrentProcOrder(orderNo);
        if (proc == null) {
            throw new ServiceException("办理单不存在，orderNo=" + orderNo);
        }

        // D3 兜底：execute 再校验一次（极端并发下 Rule 实例化后 evaluate/execute 之间其它线程已延期）
        if (proc.getExtendFlag() != null && proc.getExtendFlag() == 1) {
            throw new ServiceException("该办理单已办理过延期，不允许重复延期");
        }

        String beforeStatus = proc.getProcStatus();
        Date currentDeadline = proc.getDeadlineAt();
        if (currentDeadline == null) {
            // 受理后 deadlineAt 应该存在；防御性兜底，用当前日期作为起点（不抛异常阻断流程）
            log.warn("办理单 {} deadlineAt 为空，使用当前日期作为延期基准日", orderNo);
            currentDeadline = new Date();
        }

        // ===== 2. 计算新 deadlineAt：原 deadlineAt（D5：当天算作起点）+ delayWorkdays 个工作日 =====
        // calculateDeadlineByWorkdays SQL：where CALENDAR_DATE >= TRUNC(startDate) ... rn = workdays
        //   → startDate 当天若为工作日，rn=1 返回当天，累加 N 个工作日，正好匹配 D5
        Date newDeadline = workCalendarService.calculateDeadlineByWorkdays(currentDeadline, delayWorkdays);
        if (newDeadline == null) {
            throw new ServiceException("工作日历数据不足，无法计算" + delayWorkdays + "个工作日后的截止日，请维护工作日历后重试");
        }

        // ===== 3. 写办理单延期字段（5 项 + deadlineAt）=====
        proc.setExtendFlag(1);
        proc.setExtendStatus("EXTENDED");               // D2：暂定编码，业务价值有限，暂不配字典
        proc.setExtendDays(delayWorkdays);
        proc.setExtendNoticeAt(new Date());
        proc.setExtendEndAt(newDeadline);                // 延期截止日（同步 deadlineAt 顺延结果）
        proc.setDeadlineAt(newDeadline);
        updateProcOrder(proc, operatorName);

        // ===== 4. 聚合（含 apply.deadlineAt = max 办理单 deadlineAt）=====
        triggerAggregation(applyNo);

        // ===== 5. 审计 + 业务操作流水 =====
        String desc = String.format(
            "延期通知：原截止 %s → 新截止 %s（+%d 工作日，基准日按原 deadlineAt 当天算起）",
            DateUtils.parseDateToStr("yyyy-MM-dd", currentDeadline),
            DateUtils.parseDateToStr("yyyy-MM-dd", newDeadline),
            delayWorkdays);

        log.info("执行延期通知规则：applyNo={}, orderNo={}, delayWorkdays={}, currentDeadline={}, newDeadline={}",
                applyNo, orderNo, delayWorkdays, currentDeadline, newDeadline);

        // ★ 附件处理：软删孤儿 + 转正 valid temp 附件（从 extraParams 拿 attachIds）
        processOaAttachments(context);

        recordAuditLog(applyNo, orderNo, proc.getId(),
                StatusEventEnum.UPLOAD_DELAY_DOC.getCode(),
                "延期通知",
                desc,
                operatorId, operatorName, operatorRole, operatorIp);

        recordBizOper(applyNo, orderNo,
                StatusEventEnum.UPLOAD_DELAY_DOC.getCode(),
                "PROCESS",
                beforeStatus, beforeStatus,
                operatorId, operatorName,
                desc,
                1, "UPLOADED", 1);
    }

    /**
     * 从 extraParams.delayWorkdays 解析延期工作日数（兼容 Number / String 数字）
     */
    private Integer parseDelayWorkdays(Map<String, Object> extra)
    {
        if (extra == null) {
            return null;
        }
        Object obj = extra.get("delayWorkdays");
        if (obj == null) {
            return null;
        }
        if (obj instanceof Number) {
            return ((Number) obj).intValue();
        }
        String str = String.valueOf(obj).trim();
        if (str.isEmpty()) {
            return null;
        }
        try {
            return Integer.parseInt(str);
        } catch (NumberFormatException e) {
            log.warn("UploadDelayDocRule 无法解析 delayWorkdays={}", str);
            return null;
        }
    }
}
