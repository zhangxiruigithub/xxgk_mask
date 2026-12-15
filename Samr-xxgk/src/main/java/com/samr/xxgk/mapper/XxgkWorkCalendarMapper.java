package com.samr.xxgk.mapper;

import com.samr.xxgk.domain.XxgkWorkCalendar;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 工作日历表 Mapper接口
 *
 * @author samr
 */
public interface XxgkWorkCalendarMapper {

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
    List<XxgkWorkCalendar> selectXxgkWorkCalendarByYearMonth(@Param("year") Integer year, @Param("month") Integer month);

    /**
     * 查询指定日期范围内的工作日数量
     *
     * @param startDate 开始日期
     * @param endDate   结束日期
     * @return 工作日数量
     */
    int countWorkdaysBetween(@Param("startDate") Date startDate, @Param("endDate") Date endDate);

    /**
     * 查询指定日期范围内的所有工作日
     *
     * @param startDate 开始日期
     * @param endDate   结束日期
     * @return 工作日列表
     */
    List<Date> selectWorkdaysBetween(@Param("startDate") Date startDate, @Param("endDate") Date endDate);

    /**
     * 根据起始日期和工作日天数计算截止日期
     * 语义：起始日当天若为工作日则计为第 1 天（SQL 使用 CALENDAR_DATE &gt;= TRUNC(startDate) 闭区间）。
     * 用于延期计算（原 deadlineAt 当天为延期起点）。
     *
     * @param startDate 起始日期
     * @param workdays  工作日天数
     * @return 截止日期
     */
    Date calculateDeadlineByWorkdays(@Param("startDate") Date startDate, @Param("workdays") Integer workdays);

    /**
     * 查询基准日之后（不含当天）的第 N 个工作日
     * 语义：基准日当天不计入，从下一个自然日开始找第 N 个工作日（SQL 使用 CALENDAR_DATE &gt; TRUNC(startDate) 严格大于）。
     * 用于受理日计算：受理日 = 提交日期之后的第 N 个工作日（提交日当天不计入）。
     *
     * @param startDate 基准日期
     * @param workdays  工作日天数
     * @return 基准日之后的第 N 个工作日；若工作日历数据不足则返回 null
     */
    Date findWorkdayAfter(@Param("startDate") Date startDate, @Param("workdays") Integer workdays);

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
    int batchInsertXxgkWorkCalendar(@Param("list") List<XxgkWorkCalendar> list);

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
     * @param updateBy    更新人
     * @return 结果
     */
    int deleteXxgkWorkCalendarByDate(@Param("calendarDate") Date calendarDate, @Param("updateBy") String updateBy);

    /**
     * 批量删除工作日历
     *
     * @param calendarDates 日历日期数组
     * @param updateBy      更新人
     * @return 结果
     */
    int deleteXxgkWorkCalendarByDates(@Param("calendarDates") Date[] calendarDates, @Param("updateBy") String updateBy);

    /**
     * 按年份删除工作日历
     *
     * @param year     年份
     * @param updateBy 更新人
     * @return 结果
     */
    int deleteXxgkWorkCalendarByYear(@Param("year") Integer year, @Param("updateBy") String updateBy);

    /**
     * 校验日期是否已存在
     *
     * @param calendarDate 日历日期
     * @return 结果
     */
    int checkDateExists(Date calendarDate);

    /**
     * 根据日期查询工作日历（包含已逻辑删除的记录）
     * 用于验证逻辑删除生效：deletedFlg=1, deletedAt不为空
     *
     * @param calendarDate 日历日期
     * @return 工作日历（含已删除）
     */
    XxgkWorkCalendar selectXxgkWorkCalendarByDateIncludeDeleted(Date calendarDate);
}
