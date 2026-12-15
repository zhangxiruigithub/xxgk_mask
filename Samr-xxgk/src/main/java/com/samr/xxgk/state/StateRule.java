package com.samr.xxgk.state;

/**
 * 状态规则接口
 * 定义状态变更的规则
 *
 * @author samr
 */
public interface StateRule
{
    /**
     * 判断是否满足触发条件
     *
     * @param context 触发上下文
     * @return 是否满足条件
     */
    boolean evaluate(TriggerContext context);

    /**
     * 执行状态变更及字段修改
     *
     * @param context 触发上下文
     */
    void execute(TriggerContext context);

    /**
     * 获取规则支持的事件类型
     *
     * @return 事件类型编码
     */
    String getEventCode();
}
