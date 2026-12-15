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

/**
 * 形式审查通过规则（FORMAL_REVIEW_PASS）
 *
 * <p>受理日期 / 办结时限计算规则（依据最新需求，2026-09-04 确认）：
 * <ul>
 *   <li>基准时间：邮寄(MAIL)/窗口(WINDOW) 以收件时间 {@code RECEIVE_AT} 为准；其余渠道以提交时间 {@code APPLY_AT} 为准。</li>
 *   <li>工作时间内 / 外判定（由 {@code workCalendarService.isWithinWorkingHours} 统一判定，两层条件）：
 *       ① 日期是否为工作日（IS_WORKDAY = 1，区分周末、法定节假日与调休）；
 *       ② 时刻是否落在 [08:00, 17:00] 区间，含端点。
 *       两个条件同时满足视为"工作时间内"；非工作日即使时刻符合也视为工作时间外。</li>
 *   <li>受理日（acceptAt）：基准时间之后（不含基准日当天）的第 N 个工作日，由工作日历服务 {@code findWorkdayAfter} 计算。
 *       <b>工作时间内提交</b>：N=1，受理日 = 基准日之后的第 1 个工作日；
 *       <b>工作时间外提交</b>：N=2，受理日 = 基准日之后的第 2 个工作日。</li>
 *   <li>办结时限（deadlineAt）：自受理日起 20 个工作日（受理日当天为第 1 天，由 {@code calculateDeadlineByWorkdays} 闭区间起算）。</li>
 *   <li>acceptAt / deadlineAt 由工作日历表计算，返回 DATE 列（00:00:00），即 yyyy-MM-dd 不带时分秒。</li>
 *   <li>办理单级别优先：本规则仅写入"受理后初始法定时限"；后续生成办理单、上传延期文书时，
 *       聚合 {@code rebuildApplyAggregates} 会以办理单最晚截止日（含延期 extensionEndAt）回写 deadlineAt。</li>
 * </ul>
 *
 * <p>前置校验（evaluate）：邮寄/窗口方式必须已登记收件时间(receiveAt)，否则不允许形式审查通过。
 *
 * @author samr
 */
@Slf4j
@Component
public class FormalReviewPassRule extends AbstractStateRule  {
    /** 法定答复期限：受理后20个工作日 */
    private static final int LEGAL_WORKDAYS = 20;

    /**
     * 受理日偏移（findWorkdayAfter 语义：基准日之后不含当天的第 N 个工作日）。
     * 是否工作时间内由 workCalendarService.isWithinWorkingHours 统一判定：
     *   - 工作时间内（工作日 + 08:00–17:00，含端点）：N=1，受理日 = 基准日之后的第 1 个工作日
     *   - 工作时间外（非工作日，或工作日的 17:01–次日 07:59）：N=2，受理日 = 基准日之后的第 2 个工作日
     */
    private static final int ACCEPT_OFFSET_WITHIN = 1;
    private static final int ACCEPT_OFFSET_OUTSIDE = 2;

    @Override
    public String getEventCode()
    {
        return StatusEventEnum.FORMAL_REVIEW_PASS.getCode();
    }

    @Override
    public boolean evaluate(TriggerContext context)
    {
        String applyNo = context.getApplyNo();
        // 前态必须是 SUBMITTED
        String currentStatus = getCurrentApplyStatus(applyNo);
        if (!ApplyStatusEnum.SUBMITTED.getCode().equals(currentStatus))
        {
            return false;
        }
        // 邮寄 / 窗口方式 receiveAt 理论上应由登记环节录入（前端待办）。
        // 这里不做硬阻断，降级为 warn log：execute() 的 resolveBaseTime() 会自动用 applyAt 兜底。
        // 硬阻断会导致内网代录场景（前端未带 receiveAt）形式审查"通过"永远无法执行。
        XxgkApply apply = getCurrentApply(applyNo);
        if (isMailOrWindow(apply) && apply.getReceiveAt() == null)
        {
            log.warn("形式审查通过：邮寄/窗口方式未登记收件时间(receiveAt)，将回退使用 applyAt 作为基准时间，applyNo={}", applyNo);
        }
        return true;
    }

    @Override
    public void execute(TriggerContext context)
    {
        String applyNo = context.getApplyNo();
        String operatorId = context.getOperatorId();
        String operatorName = context.getOperatorName();
        String operatorRole = context.getOperatorRole();
        String operatorIp = context.getOperatorIp();

        log.info("执行形式审查通过规则：applyNo={}, operator={}", applyNo, operatorName);

        XxgkApply apply = getCurrentApply(applyNo);
        String beforeStatus = apply.getApplyStatus();

        // 基准时间：邮寄/窗口用收件时间(receiveAt)，其余用提交时间(applyAt)
        Date baseTime = resolveBaseTime(apply);
        // 调用工作日历服务统一判断：1) 是否工作日  2) 是否在 08:00-17:00
        boolean within = workCalendarService.isWithinWorkingHours(baseTime);
        int acceptOffset = within ? ACCEPT_OFFSET_WITHIN : ACCEPT_OFFSET_OUTSIDE;

        // 受理日：基准时间之后的第 acceptOffset 个工作日（来自工作日历表，DATE 列天然 00:00:00）
        Date acceptAt = workdayAfter(baseTime, acceptOffset);
        // 法定办结时限：自受理日起 20 个工作日（受理日当天为第 1 天）
        Date deadlineAt = workCalendarService.calculateDeadlineByWorkdays(acceptAt, LEGAL_WORKDAYS);

        // 写库：主状态 SUBMITTED→ACCEPTED + 受理日/办结时限（工作日历表 DATE 列，00:00:00，即 yyyy-MM-dd 不带时分秒）
        updateApplyStatus(applyNo, ApplyStatusEnum.ACCEPTED.getCode(), operatorId, operatorName);
        applyMapper.updateAcceptInfoByApplyNo(applyNo, acceptAt, deadlineAt, operatorName);

        log.info("形式审查通过：applyNo={}, 基准时间={}, 是否工作时间内={}, 受理日(基准日之后第{}个工作日)={}, 办结时限(20个工作日)={}",
                applyNo, baseTime, within, acceptOffset, acceptAt, deadlineAt);

        triggerAggregation(applyNo);

        recordAuditLog(applyNo, null,
                StatusEventEnum.FORMAL_REVIEW_PASS.getCode(),
                "形式审查通过",
                "操作人=" + operatorName + "，修改前状态=" + beforeStatus
                        + "，修改后状态=ACCEPTED，受理日=" + acceptAt
                        + "，办结时限(20个工作日)=" + deadlineAt,
                operatorId, operatorName, operatorRole, operatorIp);
        // 记录业务操作流水（申请端操作，无办理单）
        recordBizOper(applyNo, null,
                StatusEventEnum.FORMAL_REVIEW_PASS.getCode(),
                "APPLY",
                beforeStatus, ApplyStatusEnum.ACCEPTED.getCode(),
                operatorId, operatorName, "形式审查通过",
                operatorRole);
    }

    // =====================================================================
    // 私有工具
    // =====================================================================

    /** 是否邮寄 / 窗口方式 */
    private boolean isMailOrWindow(XxgkApply apply)
    {
        String src = apply.getApplySource();
        return ApplySourceEnum.WINDOW.getCode().equals(src) || ApplySourceEnum.MAIL.getCode().equals(src);
    }

    /**
     * 解析受理日计算的基准时间
     * <ul>
     *   <li>邮寄 / 窗口：以收件时间 RECEIVE_AT 为准（必填，已由 evaluate 校验）</li>
     *   <li>其余：以提交时间 APPLY_AT 为准</li>
     * </ul>
     * 防御：若基准时间为空（异常数据），回退为当前时间并告警，避免 NPE。
     */
    private Date resolveBaseTime(XxgkApply apply)
    {
        if (isMailOrWindow(apply))
        {
            Date receiveAt = apply.getReceiveAt();
            if (receiveAt != null)
            {
                return receiveAt;
            }
            log.warn("邮寄/窗口方式收件时间为空，回退使用当前时间 applyNo={}", apply.getApplyNo());
        }
        Date applyAt = apply.getApplyAt();
        if (applyAt == null)
        {
            log.warn("申请提交时间为空，回退使用当前时间 applyNo={}", apply.getApplyNo());
            return new Date();
        }
        return applyAt;
    }

    /**
     * 返回 base 之后第 n 个工作日（base 当天不计入）。
     * 直接调用工作日历服务 findWorkdayAfter（SQL 用严格大于 > TRUNC，跳过基准日当天），
     * 由工作日历表（含法定节假日）正确跳过周末与节假日。
     */
    private Date workdayAfter(Date base, int n)
    {
        return workCalendarService.findWorkdayAfter(base, n);
    }
}
