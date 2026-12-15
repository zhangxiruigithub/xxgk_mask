package com.samr.xxgk.state;

import com.samr.xxgk.enums.StatusEventEnum;
import com.samr.xxgk.service.IXxgkAuditOperLogService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 状态机调度器
 * 统一调度状态变更规则
 *
 * @author samr
 */
@Slf4j
@Component
public class StateMachineDispatcher
{
    @Autowired
    private List<StateRule> rules;

    @Autowired
    private IXxgkAuditOperLogService auditLogService;

    /** 规则映射表：事件编码 -> 规则 */
    private final Map<String, StateRule> ruleMap = new HashMap<>();

    /**
     * 暂不启用的兜底事件：CLOSE_APPLICATION 为人工维护兜底能力，正常业务不产生 CLOSED。
     * 代码保留（CloseApplicationRule 不删），但不参与注册，dispatch 该事件会返回"未找到事件对应的状态规则"。
     * 人工维护场景统一走 MANUAL_ADJUST（targetStatus 可选）。
     */
    private static final Set<String> DISABLED_EVENT_CODES =
            Collections.singleton(StatusEventEnum.CLOSE_APPLICATION.getCode());

    @PostConstruct
    public void init()
    {
        for (StateRule rule : rules)
        {
            if (DISABLED_EVENT_CODES.contains(rule.getEventCode()))
            {
                log.warn("兜底分支暂不启用，跳过注册：eventCode={}, rule={}",
                        rule.getEventCode(), rule.getClass().getSimpleName());
                continue;
            }
            ruleMap.put(rule.getEventCode(), rule);
            log.info("注册状态规则：{}", rule.getEventCode());
        }
        log.info("状态机初始化完成，共注册{}个规则", ruleMap.size());
    }

    /**
     * 调度状态变更（枚举方式，推荐使用）
     *
     * @param event 触发事件
     * @param context 触发上下文
     */
    public void dispatch(StatusEventEnum event, TriggerContext context)
    {
        dispatch(event.getCode(), context);
    }

    /**
     * 调度状态变更（字符串事件码，方便前端直接传 StatusEventEnum 的 code）
     *
     * @param eventCode 事件码字符串（须与 StatusEventEnum.code 或 Rule.getEventCode() 一致）
     * @param context 触发上下文
     */
    public void dispatch(String eventCode, TriggerContext context)
    {
        log.info("状态机调度：eventCode={}, applyNo={}, orderNo={}",
                eventCode, context.getApplyNo(), context.getOrderNo());

        StateRule rule = ruleMap.get(eventCode);
        if (rule == null)
        {
            log.error("未找到事件对应的状态规则：eventCode={}, 已注册规则={}", eventCode, ruleMap.keySet());
            throw new IllegalArgumentException("未找到事件对应的状态规则：" + eventCode
                    + "（请确认 Rule 已实现且 getEventCode 与事件码一致，已注册：" + ruleMap.keySet() + "）");
        }

        // 评估是否满足触发条件
        if (!rule.evaluate(context))
        {
            log.warn("不满足规则触发条件：eventCode={}, rule={}, applyNo={},status={}",
                    eventCode, rule.getClass().getSimpleName(), context.getApplyNo());
            throw new IllegalStateException("不满足规则触发条件：" + eventCode
                    + "（当前申请/办理单状态不允许执行此操作，请检查前态校验逻辑 rule="
                    + rule.getClass().getSimpleName() + "）");
        }

        try
        {
            // 执行状态变更
            rule.execute(context);
            log.info("状态变更成功：eventCode={}, rule={}, applyNo={}",
                    eventCode, rule.getClass().getSimpleName(), context.getApplyNo());
        }
        catch (IllegalArgumentException | IllegalStateException e)
        {
            // 业务类异常原样抛出，保留具体提示
            log.warn("状态变更业务异常：eventCode={}, applyNo={}, msg={}",
                    eventCode, context.getApplyNo(), e.getMessage());
            throw e;
        }
        catch (Exception e)
        {
            log.error("状态变更系统异常：eventCode={}, applyNo={}", eventCode, context.getApplyNo(), e);
            throw new RuntimeException("状态变更失败：" + e.getMessage(), e);
        }
    }
}
