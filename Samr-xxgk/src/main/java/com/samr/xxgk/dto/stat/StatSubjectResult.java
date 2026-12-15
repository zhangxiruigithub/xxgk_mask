package com.samr.xxgk.dto.stat;

import java.io.Serializable;
import java.util.List;

/**
 * 申请主体 × 完成状态统计返回结构
 *
 * 供前端"堆积柱 + 双环形图"消费：
 *   subjects       → 堆积柱 X 轴标签 ['个人','企业']
 *   completed      → 堆积柱 series 已完成
 *   uncompleted    → 堆积柱 series 未完成
 *   personalTotal / personalCompleted / personalUncompleted → 个人环形图
 *   enterpriseTotal / enterpriseCompleted / enterpriseUncompleted → 企业环形图
 */
public class StatSubjectResult implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** X 轴标签 ['个人', '企业'] */
    private List<String> subjects;
    /** 已完成 series：[个人完成数, 企业完成数] */
    private List<Integer> completed;
    /** 未完成 series：[个人未完成数, 企业未完成数] */
    private List<Integer> uncompleted;

    /** 汇总 */
    private int total;            // 全部申请单
    private int completedSum;     // 全部已完成
    private int uncompletedSum;   // 全部未完成

    /** 个人 */
    private int personalTotal;
    private int personalCompleted;
    private int personalUncompleted;

    /** 企业 */
    private int enterpriseTotal;
    private int enterpriseCompleted;
    private int enterpriseUncompleted;

    public List<String> getSubjects() { return subjects; }
    public void setSubjects(List<String> subjects) { this.subjects = subjects; }
    public List<Integer> getCompleted() { return completed; }
    public void setCompleted(List<Integer> completed) { this.completed = completed; }
    public List<Integer> getUncompleted() { return uncompleted; }
    public void setUncompleted(List<Integer> uncompleted) { this.uncompleted = uncompleted; }
    public int getTotal() { return total; }
    public void setTotal(int total) { this.total = total; }
    public int getCompletedSum() { return completedSum; }
    public void setCompletedSum(int completedSum) { this.completedSum = completedSum; }
    public int getUncompletedSum() { return uncompletedSum; }
    public void setUncompletedSum(int uncompletedSum) { this.uncompletedSum = uncompletedSum; }
    public int getPersonalTotal() { return personalTotal; }
    public void setPersonalTotal(int personalTotal) { this.personalTotal = personalTotal; }
    public int getPersonalCompleted() { return personalCompleted; }
    public void setPersonalCompleted(int personalCompleted) { this.personalCompleted = personalCompleted; }
    public int getPersonalUncompleted() { return personalUncompleted; }
    public void setPersonalUncompleted(int personalUncompleted) { this.personalUncompleted = personalUncompleted; }
    public int getEnterpriseTotal() { return enterpriseTotal; }
    public void setEnterpriseTotal(int enterpriseTotal) { this.enterpriseTotal = enterpriseTotal; }
    public int getEnterpriseCompleted() { return enterpriseCompleted; }
    public void setEnterpriseCompleted(int enterpriseCompleted) { this.enterpriseCompleted = enterpriseCompleted; }
    public int getEnterpriseUncompleted() { return enterpriseUncompleted; }
    public void setEnterpriseUncompleted(int enterpriseUncompleted) { this.enterpriseUncompleted = enterpriseUncompleted; }
}
