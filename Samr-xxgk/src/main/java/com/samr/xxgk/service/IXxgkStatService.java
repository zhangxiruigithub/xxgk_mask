package com.samr.xxgk.service;

import com.samr.xxgk.dto.stat.StatMonthlyTrendResult;
import com.samr.xxgk.dto.stat.StatMonthlyUsageResult;
import com.samr.xxgk.dto.stat.StatPieResult;
import com.samr.xxgk.dto.stat.StatSubjectResult;

/**
 * 统计报表 Service接口
 *
 * @author samr
 */
public interface IXxgkStatService
{
    /**
     * 申请主体类型统计（饼图）
     *
     * @param statYear  申请年份（可选，null 表示全部）
     * @param statMonth 申请月份（可选，null 表示全部）
     * @return 饼图统一结构（series 含中文名称和数量）
     */
    StatPieResult statApplicantType(Integer statYear, Integer statMonth);

    /**
     * 答复状态统计（饼图）
     *
     * @param statYear  申请年份（可选）
     * @param statMonth 申请月份（可选）
     * @return 饼图统一结构
     */
    StatPieResult statAnswerStatus(Integer statYear, Integer statMonth);

    /**
     * 申请书按月统计（柱状/折线趋势 + 主体分类）
     *
     * @param statYear 申请年份（必填，null 时取当年）
     * @return 月度趋势结构，固定返回 12 个月
     */
    StatMonthlyTrendResult statMonthlyApply(String startMonth, String endMonth);

    /**
     * 用途类型按月统计（堆叠柱状）
     *
     * @param startDate 起始日期 YYYY-MM-DD（null 时默认当年 1/1）
     * @param endDate   结束日期 YYYY-MM-DD（null 时默认今天）
     * @return 用途按月堆叠结构
     */
    StatMonthlyUsageResult statMonthlyUsage(String startDate, String endDate);

    /**
     * 申请主体 × 完成状态统计（堆积柱 + 双环形图共用）
     *
     * @param startDate 起始日期 "YYYY-MM-DD"（必填）
     * @param endDate   结束日期 "YYYY-MM-DD"（必填）
     * @return 主体 × 完成状态结构
     */
    StatSubjectResult statSubjectCompletion(String startDate, String endDate);

    /**
     * 获取信息方式按月统计（堆叠柱状）
     *
     * @param statYear 申请年份（必填，null 时取当年）
     * @return 月度堆积结构（复用 StatMonthlyUsageResult）
     */
    StatMonthlyUsageResult statMonthlyInfoFormat(String startDate, String endDate);
}
