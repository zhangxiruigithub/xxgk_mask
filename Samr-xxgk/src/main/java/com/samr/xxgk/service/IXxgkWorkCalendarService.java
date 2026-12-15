package com.samr.xxgk.service;

import com.samr.xxgk.domain.XxgkWorkCalendar;

import java.util.Date;
import java.util.List;

/**
 * 工作日历表 Service接口
 *
 * @author samr
 */
public interface IXxgkWorkCalendarService {

    /**
     * 根据日期查询工作日历
     *
     * @param calendarDate 日历日期
     * @return 工作日历
     */
    XxgkWorkCalendar selectXxgkWorkCalendarByDate(Date calendarDate);

    /**
     * 查询工作日历列表
     *
     * @param xxgkWorkCalendar 工作日历
     * @return 工作日历集合
     */
    List<XxgkWorkCalendar> selectXxgkWorkCalendarList(XxgkWorkCalendar xxgkWorkCalendar);

    /**
     * 按年份查询工作日历列表
     *
     * @param year 年份
     * @return 工作日历集合
     */
    List<XxgkWorkCalendar> selectXxgkWorkCalendarByYear(Integer year);

    /**
     * 按年份和月份查询工作日历列表
     *
     * @param year  年份
     * @param month 月份
     * @return 工作日历集合
     */
    List<XxgkWorkCalendar> selectXxgkWorkCalendarByYearMonth(Integer year, Integer month);

    /**
     * 查询指定日期范围内的工作日数量
     *
     * @param startDate 开始日期
     * @param endDate   结束日期
     * @return 工作日数量
     */
    int countWorkdaysBetween(Date startDate, Date endDate);

    /**
     * 查询指定日期范围内的所有工作日
     *
     * @param startDate 开始日期
     * @param endDate   结束日期
     * @return 工作日列表
     */
    List<Date> selectWorkdaysBetween(Date startDate, Date endDate);

    /**
     * 根据起始日期和工作日天数计算截止日期
     * 语义：起始日当天若为工作日则计为第 1 天（闭区间起算）。
     * 用于延期计算（原 deadlineAt 当天为延期起点）。
     *
     * @param startDate 起始日期
     * @param workdays  工作日天数
     * @return 截止日期
     */
    Date calculateDeadlineByWorkdays(Date startDate, Integer workdays);

    /**
     * 查询基准日之后（不含当天）的第 N 个工作日
     * 语义：基准日当天不计入，从下一个自然日开始找第 N 个工作日。
     * 用于受理日计算：受理日 = 提交日期之后的第 N 个工作日（提交日当天不计入）。
     *
     * @param startDate 基准日期（提交日期/收件日期）
     * @param workdays  工作日天数（工作时间内部提交传 1，工作时间外部提交传 2）
     * @return 基准日之后的第 N 个工作日；若工作日历数据不足则返回 null
     */
    Date findWorkdayAfter(Date startDate, Integer workdays);

    /**
     * 判断指定日期是否为工作日
     *
     * @param date 日期
     * @return true-工作日 false-非工作日（含周末、法定节假日）
     */
    boolean isWorkday(Date date);

    /**
     * 判断指定时间是否在"工作时间内"，综合两层判定：
     *   1) 日期是否为工作日（优先读取工作日历表，IS_WORKDAY = 1）；
     *   2) 时刻是否落在标准工作区间 [08:00, 17:00]，含端点。
     * 两个条件同时满足才返回 true；非工作日即使时刻符合也视为工作时间外。
     * 用于受理日偏移量决策：工作时间内 → 偏移 1，工作时间外 → 偏移 2。
     *
     * @param date 时间（含日期与时刻）
     * @return true-工作日且在08:00-17:00范围内；false-日期非法或非工作日或超出工作时间
     */
    boolean isWithinWorkingHours(Date date);

    /**
     * 新增工作日历
     *
     * @param xxgkWorkCalendar 工作日历
     * @return 结果
     */
    int insertXxgkWorkCalendar(XxgkWorkCalendar xxgkWorkCalendar);

    /**
     * 批量新增工作日历
     *
     * @param list 工作日历列表
     * @return 结果
     */
    int batchInsertXxgkWorkCalendar(List<XxgkWorkCalendar> list);

    /**
     * 修改工作日历
     *
     * @param xxgkWorkCalendar 工作日历
     * @return 结果
     */
    int updateXxgkWorkCalendar(XxgkWorkCalendar xxgkWorkCalendar);

    /**
     * 删除工作日历
     *
     * @param calendarDate 日历日期
     * @param updateBy     更新人
     * @return 结果
     */
    int deleteXxgkWorkCalendarByDate(Date calendarDate, String updateBy);

    /**
     * 批量删除工作日历
     *
     * @param calendarDates 日历日期数组
     * @param updateBy      更新人
     * @return 结果
     */
    int deleteXxgkWorkCalendarByDates(Date[] calendarDates, String updateBy);

    /**
     * 按年份删除工作日历
     *
     * @param year     年份
     * @param updateBy 更新人
     * @return 结果
     */
    int deleteXxgkWorkCalendarByYear(Integer year, String updateBy);

    /**
     * 校验日期是否已存在
     *
     * @param calendarDate 日历日期
     * @return true-不存在 false-已存在
     */
    boolean checkDateNotExists(Date calendarDate);
}
