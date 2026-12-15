package com.samr.xxgk.mapper;

import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 统计报表 Mapper接口
 *
 * @author samr
 */
public interface XxgkStatMapper
{
    /**
     * 申请主体类型统计（饼图）
     * APPLICANT_TYPE: NATURAL-公民 CORP-法人
     *
     * @param statYear  申请年份（可选）
     * @param statMonth 申请月份（可选）
     * @return 统计结果集合，包含 APPLICANT_TYPE、COUNT 字段
     */
    public List<Map<String, Object>> statApplicantType(@Param("statYear") Integer statYear,
                                                       @Param("statMonth") Integer statMonth);

    /**
     * 答复状态统计（饼图）
     * 根据 ACCEPT_AT 是否为空判断已答复/待答复；HAS_EXTEND=1 表示已延期
     *
     * @param statYear  申请年份（可选）
     * @param statMonth 申请月份（可选）
     * @return 统计结果集合，包含 STATUS、COUNT 字段
     */
    public List<Map<String, Object>> statAnswerStatus(@Param("statYear") Integer statYear,
                                                      @Param("statMonth") Integer statMonth);

    /**
     * 办理单按月统计（月度趋势 + 答复状态堆积）
     *
     * @param startMonth 起始月份，格式 "YYYY-MM"（必填）
     * @param endMonth   结束月份，格式 "YYYY-MM"（必填）
     * @return 统计结果集合，包含 MONTH、TOTAL、ANSWERED、UNANSWERED
     */
    public List<Map<String, Object>> statMonthlyApply(@Param("startMonth") String startMonth,
                                                      @Param("endMonth")   String endMonth);

    /**
     * 用途类型按月统计（堆叠柱状）
     *
     * @param startDate 起始日期 YYYY-MM-DD（必填）
     * @param endDate   结束日期 YYYY-MM-DD（必填）
     * @return 统计结果集合，包含 MONTH_NUM / USAGE_CODE / COUNT（仅返回有数据的月份）
     */
    public List<Map<String, Object>> statMonthlyUsage(@Param("startDate") String startDate,
                                                       @Param("endDate")   String endDate);

    /**
     * 申请主体 × 完成状态统计（堆积柱 + 双环形图共用）
     *
     * @param startDate 起始日期，格式 "YYYY-MM-DD"（必填）
     * @param endDate   结束日期，格式 "YYYY-MM-DD"（必填）
     * @return 每行一个主体类型，包含 APPLICANT_TYPE / TOTAL / COMPLETED / UNCOMPLETED
     */
    public List<Map<String, Object>> statSubjectCompletion(@Param("startDate") String startDate,
                                                            @Param("endDate")   String endDate);

    /**
     * 获取信息方式按月统计（堆叠柱状）
     *
     * @param startDate 起始日期 YYYY-MM-DD（必填）
     * @param endDate   结束日期 YYYY-MM-DD（必填）
     * @return 统计结果集合，包含 MONTH / FORMAT_CODE / COUNT（仅返回有数据的月份）
     */
    public List<Map<String, Object>> statMonthlyInfoFormat(@Param("startDate") String startDate,
                                                           @Param("endDate")   String endDate);
}
