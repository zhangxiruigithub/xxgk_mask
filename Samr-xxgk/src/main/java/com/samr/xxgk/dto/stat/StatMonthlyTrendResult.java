package com.samr.xxgk.dto.stat;

import java.io.Serializable;
import java.util.List;

/**
 * 月度申请量趋势返回结构
 * 前端折线/柱状图直接消费
 *
 * @author samr
 */
public class StatMonthlyTrendResult implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 月份标签 [1, 2, ..., 12]（固定 12 项） */
    private List<Integer> months;

    /** 每月申请总数 */
    private List<Integer> total;

    /** 每月已答复办理单数（PROC_STATUS = ANSWERED / FINISHED / REVOKED） */
    private List<Integer> answered;

    /** 每月未答复办理单数（其他所有状态） */
    private List<Integer> unanswered;

    /** 年度申请总数 */
    private Integer yearTotal;

    /** 年度已答复总数 */
    private Integer yearAnswered;

    public List<Integer> getMonths() { return months; }
    public void setMonths(List<Integer> months) { this.months = months; }

    public List<Integer> getTotal() { return total; }
    public void setTotal(List<Integer> total) { this.total = total; }

    public List<Integer> getAnswered() { return answered; }
    public void setAnswered(List<Integer> answered) { this.answered = answered; }

    public List<Integer> getUnanswered() { return unanswered; }
    public void setUnanswered(List<Integer> unanswered) { this.unanswered = unanswered; }

    public Integer getYearTotal() { return yearTotal; }
    public void setYearTotal(Integer yearTotal) { this.yearTotal = yearTotal; }

    public Integer getYearAnswered() { return yearAnswered; }
    public void setYearAnswered(Integer yearAnswered) { this.yearAnswered = yearAnswered; }
}
