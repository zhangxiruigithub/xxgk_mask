package com.samr.xxgk.mapper;

import com.samr.SamrApplication;
import com.samr.xxgk.domain.XxgkWorkCalendar;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.transaction.annotation.Transactional;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

/**
 * 工作日历 Mapper 测试类
 * 覆盖所有实体字段：
 * - 日期：calendarDate
 * - 工作日标记：isWorkday
 * - 日期类型：dateType
 * - 节假日：holidayName
 * - 年月：calendarYear, calendarMonth
 * - 星期：weekday
 * - 备注：remark
 * - 逻辑删除：deletedFlg, deletedAt
 *
 * 同时覆盖特殊方法：
 * - countWorkdaysBetween, selectWorkdaysBetween, calculateDeadlineByWorkdays
 * - batchInsert, deleteXxgkWorkCalendarByYear, deleteXxgkWorkCalendarByDates
 *
 * @author samr
 */
@RunWith(SpringRunner.class)
@ActiveProfiles({"druid"})
@Transactional
@SpringBootTest(classes = SamrApplication.class)
public class XxgkWorkCalendarMapperTest {

    @Autowired
    private XxgkWorkCalendarMapper xxgkWorkCalendarMapper;

    private SimpleDateFormat sdfDate;
    private Date monday;    // 周一
    private Date tuesday;   // 周二
    private Date wednesday; // 周三
    private Date saturday;  // 周六
    private Date sunday;    // 周日
    private Date holiday;   // 节假日（放在周三，调休非工作日）

    /**
     * 准备测试日期：取2026年8月的固定星期
     * 2026-08-03 周一, 08-04 周二, 08-05 周三, 08-08 周六, 08-09 周日
     */
    @Before
    public void setUp() throws Exception {
        sdfDate = new SimpleDateFormat("yyyy-MM-dd");
        monday = sdfDate.parse("2026-08-03");
        tuesday = sdfDate.parse("2026-08-04");
        wednesday = sdfDate.parse("2026-08-05");
        saturday = sdfDate.parse("2026-08-08");
        sunday = sdfDate.parse("2026-08-09");
        holiday = sdfDate.parse("2026-08-05"); // 周三设为节假日调休
    }

    /**
     * 创建工作日历记录
     */
    private XxgkWorkCalendar createCalendar(Date date, int isWorkday, String dateType,
                                             String holidayName, int year, int month, int weekday) {
        XxgkWorkCalendar cal = new XxgkWorkCalendar();
        cal.setCalendarDate(date);
        cal.setIsWorkday(isWorkday);
        cal.setDateType(dateType);
        cal.setHolidayName(holidayName);
        cal.setCalendarYear(year);
        cal.setCalendarMonth(month);
        cal.setWeekday(weekday);
        cal.setDeletedFlg(0);
        cal.setCreateBy("test_calendar");
        cal.setRemark("工作日历测试-" + sdfDate.format(date));
        return cal;
    }

    /**
     * 插入一周工作日历(2026-08-03 到 2026-08-09)
     * 周三调休为非工作日(节假日)，周六日非工作日，其他工作日
     */
    private void insertOneWeek() {
        // 周一 - 工作日
        xxgkWorkCalendarMapper.insertXxgkWorkCalendar(
                createCalendar(monday, 1, "WORKDAY", null, 2026, 8, 1));
        // 周二 - 工作日
        xxgkWorkCalendarMapper.insertXxgkWorkCalendar(
                createCalendar(tuesday, 1, "WORKDAY", null, 2026, 8, 2));
        // 周三 - 节假日调休
        xxgkWorkCalendarMapper.insertXxgkWorkCalendar(
                createCalendar(wednesday, 0, "HOLIDAY", "市成立纪念日", 2026, 8, 3));
        // 周四 - 工作日(2026-08-06)
        try {
            Date thursday = sdfDate.parse("2026-08-06");
            xxgkWorkCalendarMapper.insertXxgkWorkCalendar(
                    createCalendar(thursday, 1, "WORKDAY", null, 2026, 8, 4));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        // 周五 - 工作日(2026-08-07)
        try {
            Date friday = sdfDate.parse("2026-08-07");
            xxgkWorkCalendarMapper.insertXxgkWorkCalendar(
                    createCalendar(friday, 1, "WORKDAY", null, 2026, 8, 5));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        // 周六 - 休息日
        xxgkWorkCalendarMapper.insertXxgkWorkCalendar(
                createCalendar(saturday, 0, "WEEKEND", null, 2026, 8, 6));
        // 周日 - 休息日
        xxgkWorkCalendarMapper.insertXxgkWorkCalendar(
                createCalendar(sunday, 0, "WEEKEND", null, 2026, 8, 7));
    }

    // ==================== 新增测试 ====================

    /**
     * 测试单条新增工作日历 - 完整字段
     */
    @Test
    public void testInsertXxgkWorkCalendar_FullFields() {
        XxgkWorkCalendar cal = createCalendar(
                monday, 1, "WORKDAY", null, 2026, 8, 1);

        int result = xxgkWorkCalendarMapper.insertXxgkWorkCalendar(cal);
        Assert.assertEquals("插入应成功", 1, result);

        // 回读验证
        XxgkWorkCalendar saved = xxgkWorkCalendarMapper.selectXxgkWorkCalendarByDate(monday);
        Assert.assertNotNull("回读数据不应为空", saved);
        Assert.assertEquals("日期应一致", sdfDate.format(monday), sdfDate.format(saved.getCalendarDate()));
        Assert.assertEquals("isWorkday应为1(工作日)", Integer.valueOf(1), saved.getIsWorkday());
        Assert.assertEquals("dateType应为WORKDAY", "WORKDAY", saved.getDateType());
        Assert.assertNull("工作日holidayName应为null", saved.getHolidayName());
        Assert.assertEquals("年份应为2026", Integer.valueOf(2026), saved.getCalendarYear());
        Assert.assertEquals("月份应为8", Integer.valueOf(8), saved.getCalendarMonth());
        Assert.assertEquals("星期应为1(周一)", Integer.valueOf(1), saved.getWeekday());
        Assert.assertEquals("deletedFlg应为0", Integer.valueOf(0), saved.getDeletedFlg());
        Assert.assertEquals("创建人应一致", "test_calendar", saved.getCreateBy());
        Assert.assertTrue("备注包含日期", saved.getRemark().contains(sdfDate.format(monday)));

        System.out.println("单条工作日历完整字段验证通过");
    }

    /**
     * 测试新增节假日（非工作日）
     */
    @Test
    public void testInsertXxgkWorkCalendar_Holiday() {
        XxgkWorkCalendar cal = createCalendar(
                holiday, 0, "HOLIDAY", "市成立纪念日", 2026, 8, 3);

        xxgkWorkCalendarMapper.insertXxgkWorkCalendar(cal);
        XxgkWorkCalendar saved = xxgkWorkCalendarMapper.selectXxgkWorkCalendarByDate(holiday);

        Assert.assertEquals("节假日应为非工作日", Integer.valueOf(0), saved.getIsWorkday());
        Assert.assertEquals("日期类型应为HOLIDAY", "HOLIDAY", saved.getDateType());
        Assert.assertEquals("节假日名称应为市成立纪念日", "市成立纪念日", saved.getHolidayName());
    }

    /**
     * 测试dateType枚举覆盖：WORKDAY / WEEKEND / HOLIDAY / ADJUSTED_WORKDAY / SPECIAL
     */
    @Test
    public void testInsertXxgkWorkCalendar_AllDateTypes() throws Exception {
        String[][] configs = {
                {"2026-08-10", "1", "WORKDAY", null, "2026", "8", "1"},
                {"2026-08-15", "0", "WEEKEND", null, "2026", "8", "6"},
                {"2026-10-01", "0", "HOLIDAY", "国庆节", "2026", "10", "4"},
                {"2026-10-10", "1", "ADJUSTED_WORKDAY", "国庆调休上班", "2026", "10", "6"},
                {"2026-12-31", "1", "SPECIAL", "年终结算日", "2026", "12", "4"},
        };
        for (String[] cfg : configs) {
            XxgkWorkCalendar cal = new XxgkWorkCalendar();
            cal.setCalendarDate(sdfDate.parse(cfg[0]));
            cal.setIsWorkday(Integer.parseInt(cfg[1]));
            cal.setDateType(cfg[2]);
            cal.setHolidayName(cfg[3]);
            cal.setCalendarYear(Integer.parseInt(cfg[4]));
            cal.setCalendarMonth(Integer.parseInt(cfg[5]));
            cal.setWeekday(Integer.parseInt(cfg[6]));
            cal.setDeletedFlg(0);
            cal.setCreateBy("test_type");
            int r = xxgkWorkCalendarMapper.insertXxgkWorkCalendar(cal);
            Assert.assertEquals("插入" + cfg[2] + "应成功", 1, r);
        }
        System.out.println("5种dateType枚举覆盖完成");
    }

    /**
     * 测试批量新增工作日历
     */
    @Test
    public void testBatchInsertXxgkWorkCalendar() throws Exception {
        List<XxgkWorkCalendar> list = new ArrayList<>();
        // 生成2026年9月1日-10日
        for (int i = 1; i <= 10; i++) {
            Date d = sdfDate.parse("2026-09-" + String.format("%02d", i));
            Calendar c = Calendar.getInstance();
            c.setTime(d);
            int weekday = c.get(Calendar.DAY_OF_WEEK);
            // Calendar: SUNDAY=1..SATURDAY=7 → 转换1=周一..7=周日
            int weekdayConverted = (weekday == 1) ? 7 : weekday - 1;
            boolean isWorkday = weekdayConverted <= 5;

            XxgkWorkCalendar cal = new XxgkWorkCalendar();
            cal.setCalendarDate(d);
            cal.setIsWorkday(isWorkday ? 1 : 0);
            cal.setDateType(isWorkday ? "WORKDAY" : "WEEKEND");
            cal.setCalendarYear(2026);
            cal.setCalendarMonth(9);
            cal.setWeekday(weekdayConverted);
            cal.setDeletedFlg(0);
            cal.setCreateBy("test_batch");
            list.add(cal);
        }

        int result = xxgkWorkCalendarMapper.batchInsertXxgkWorkCalendar(list);
        Assert.assertEquals("批量插入应返回10", 10, result);

        // 验证按年份查询
        List<XxgkWorkCalendar> septList = xxgkWorkCalendarMapper.selectXxgkWorkCalendarByYearMonth(2026, 9);
        Assert.assertEquals("9月应返回10条日历", 10, septList.size());
    }

    // ==================== 查询测试 ====================

    /**
     * 测试根据日期查询工作日历
     */
    @Test
    public void testSelectXxgkWorkCalendarByDate() {
        xxgkWorkCalendarMapper.insertXxgkWorkCalendar(
                createCalendar(monday, 1, "WORKDAY", null, 2026, 8, 1));

        XxgkWorkCalendar result = xxgkWorkCalendarMapper.selectXxgkWorkCalendarByDate(monday);
        Assert.assertNotNull("应查询到周一的日历", result);
        Assert.assertEquals(Integer.valueOf(1), result.getWeekday());
    }

    /**
     * 测试根据日期查询 - 不存在返回null
     */
    @Test
    public void testSelectXxgkWorkCalendarByDate_NotFound() throws Exception {
        XxgkWorkCalendar result = xxgkWorkCalendarMapper.selectXxgkWorkCalendarByDate(
                sdfDate.parse("2099-01-01"));
        Assert.assertNull("不存在的日期应返回null", result);
    }

    /**
     * 测试查询列表
     */
    @Test
    public void testSelectXxgkWorkCalendarList() {
        insertOneWeek();
        XxgkWorkCalendar query = new XxgkWorkCalendar();
        query.setCalendarYear(2026);
        query.setCalendarMonth(8);
        List<XxgkWorkCalendar> list = xxgkWorkCalendarMapper.selectXxgkWorkCalendarList(query);
        Assert.assertTrue("8月日历至少7条", list.size() >= 7);
    }

    /**
     * 测试按年份查询
     */
    @Test
    public void testSelectXxgkWorkCalendarByYear() {
        insertOneWeek();
        List<XxgkWorkCalendar> list = xxgkWorkCalendarMapper.selectXxgkWorkCalendarByYear(2026);
        Assert.assertTrue("2026年日历至少7条", list.size() >= 7);
    }

    /**
     * 测试按年月查询
     */
    @Test
    public void testSelectXxgkWorkCalendarByYearMonth() {
        insertOneWeek();
        List<XxgkWorkCalendar> list = xxgkWorkCalendarMapper.selectXxgkWorkCalendarByYearMonth(2026, 8);
        Assert.assertTrue("8月日历至少7条", list.size() >= 7);
    }

    /**
     * 测试计算日期范围内工作日数量
     */
    @Test
    public void testCountWorkdaysBetween() throws Exception {
        insertOneWeek();
        // 2026-08-03(周一) 到 2026-08-09(周日)
        // 工作日：周一、周二、周四、周五 = 4天（周三节假日调休）
        Date start = sdfDate.parse("2026-08-03");
        Date end = sdfDate.parse("2026-08-09");
        int count = xxgkWorkCalendarMapper.countWorkdaysBetween(start, end);
        Assert.assertEquals("一周内工作日应为4天（周三节假日）", 4, count);
    }

    /**
     * 测试查询日期范围内所有工作日
     */
    @Test
    public void testSelectWorkdaysBetween() throws Exception {
        insertOneWeek();
        Date start = sdfDate.parse("2026-08-03");
        Date end = sdfDate.parse("2026-08-09");
        List<Date> workdays = xxgkWorkCalendarMapper.selectWorkdaysBetween(start, end);

        Assert.assertEquals("工作日应为4天", 4, workdays.size());
        String[] expected = {"2026-08-03", "2026-08-04", "2026-08-06", "2026-08-07"};
        for (int i = 0; i < expected.length; i++) {
            Assert.assertEquals("第" + i + "个工作日应为" + expected[i],
                    expected[i], sdfDate.format(workdays.get(i)));
        }
    }

    /**
     * 测试根据起始日期和工作日天数计算截止日期
     * 起始：2026-08-03(周一)，3个工作日 → 周四(08-06)
     */
    @Test
    public void testCalculateDeadlineByWorkdays() throws Exception {
        insertOneWeek();
        Date start = sdfDate.parse("2026-08-03");
        Date deadline = xxgkWorkCalendarMapper.calculateDeadlineByWorkdays(start, 3);
        Assert.assertNotNull("计算截止日期不应为空", deadline);
        Assert.assertEquals("3个工作日后应为2026-08-06(周四)",
                "2026-08-06", sdfDate.format(deadline));
    }

    /**
     * 测试日期存在性校验
     */
    @Test
    public void testCheckDateExists() {
        xxgkWorkCalendarMapper.insertXxgkWorkCalendar(
                createCalendar(monday, 1, "WORKDAY", null, 2026, 8, 1));

        int exists = xxgkWorkCalendarMapper.checkDateExists(monday);
        Assert.assertTrue("已存在的日期check应>0", exists > 0);

        try {
            int notExists = xxgkWorkCalendarMapper.checkDateExists(sdfDate.parse("2099-01-01"));
            Assert.assertEquals("不存在的日期check应为0", 0, notExists);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    // ==================== 更新测试 ====================

    /**
     * 测试修改工作日历 - 调休修改
     */
    @Test
    public void testUpdateXxgkWorkCalendar() {
        // 周六原本是休息日，改为调休上班
        XxgkWorkCalendar weekend = createCalendar(
                saturday, 0, "WEEKEND", null, 2026, 8, 6);
        xxgkWorkCalendarMapper.insertXxgkWorkCalendar(weekend);

        XxgkWorkCalendar update = new XxgkWorkCalendar();
        update.setCalendarDate(saturday);
        update.setIsWorkday(1);
        update.setDateType("ADJUSTED_WORKDAY");
        update.setHolidayName("国庆节调休上班");
        update.setUpdateBy("test_admin");
        update.setRemark("因国庆长假调休，周六补班");

        int result = xxgkWorkCalendarMapper.updateXxgkWorkCalendar(update);
        Assert.assertEquals("更新应成功", 1, result);

        XxgkWorkCalendar updated = xxgkWorkCalendarMapper.selectXxgkWorkCalendarByDate(saturday);
        Assert.assertEquals("调休后应为工作日", Integer.valueOf(1), updated.getIsWorkday());
        Assert.assertEquals("类型应为ADJUSTED_WORKDAY", "ADJUSTED_WORKDAY", updated.getDateType());
        Assert.assertEquals("调休名称应为国庆节调休上班", "国庆节调休上班", updated.getHolidayName());
    }

    // ==================== 删除测试 ====================

    /**
     * 测试根据日期删除工作日历
     * 覆盖字段：deletedFlg, deletedAt
     */
    @Test
    public void testDeleteXxgkWorkCalendarByDate() {
        xxgkWorkCalendarMapper.insertXxgkWorkCalendar(
                createCalendar(monday, 1, "WORKDAY", null, 2026, 8, 1));
        // 删除前验证：IncludeDeleted能查到，deletedFlg=0
        XxgkWorkCalendar before = xxgkWorkCalendarMapper.selectXxgkWorkCalendarByDateIncludeDeleted(monday);
        Assert.assertNotNull("删除前应存在", before);
        Assert.assertEquals("删除前 deletedFlg 应为0", Integer.valueOf(0), before.getDeletedFlg());
        Assert.assertNull("删除前 deletedAt 应为null", before.getDeletedAt());

        int result = xxgkWorkCalendarMapper.deleteXxgkWorkCalendarByDate(monday, "test_admin");
        Assert.assertEquals("删除应成功", 1, result);

        // 验证1：常规查询返回null（DELETED_FLG=0过滤生效）
        Assert.assertNull("删除后常规查询应返回null",
                xxgkWorkCalendarMapper.selectXxgkWorkCalendarByDate(monday));

        // 验证2：IncludeDeleted能查到，deletedFlg=1，deletedAt不为空
        XxgkWorkCalendar record = xxgkWorkCalendarMapper.selectXxgkWorkCalendarByDateIncludeDeleted(monday);
        Assert.assertNotNull("逻辑删除后记录仍应存在", record);
        Assert.assertEquals("逻辑删除后 deletedFlg 应为1", Integer.valueOf(1), record.getDeletedFlg());
        Assert.assertNotNull("逻辑删除后 deletedAt 应不为空", record.getDeletedAt());

        System.out.println("按日期删除工作日历验证通过，含deletedFlg/deletedAt字段检查");
    }

    /**
     * 测试批量删除工作日历
     * 覆盖字段：deletedFlg, deletedAt
     */
    @Test
    public void testDeleteXxgkWorkCalendarByDates() {
        insertOneWeek();
        Date[] dates = {monday, tuesday, saturday, sunday};
        int result = xxgkWorkCalendarMapper.deleteXxgkWorkCalendarByDates(dates, "test_admin");
        Assert.assertEquals("批量删除应删除4条", 4, result);

        for (Date d : dates) {
            // 验证1：常规查询返回null
            Assert.assertNull("删除后常规查询应返回null",
                    xxgkWorkCalendarMapper.selectXxgkWorkCalendarByDate(d));

            // 验证2：IncludeDeleted能查到，deletedFlg=1，deletedAt不为空
            XxgkWorkCalendar record = xxgkWorkCalendarMapper.selectXxgkWorkCalendarByDateIncludeDeleted(d);
            Assert.assertNotNull("逻辑删除后记录仍应存在: " + sdfDate.format(d), record);
            Assert.assertEquals("逻辑删除后 deletedFlg 应为1: " + sdfDate.format(d),
                    Integer.valueOf(1), record.getDeletedFlg());
            Assert.assertNotNull("逻辑删除后 deletedAt 应不为空: " + sdfDate.format(d),
                    record.getDeletedAt());
        }

        System.out.println("批量删除工作日历验证通过，4条全部含deletedFlg/deletedAt字段检查");
    }

    /**
     * 测试按年份删除工作日历
     * 覆盖字段：deletedFlg, deletedAt
     */
    @Test
    public void testDeleteXxgkWorkCalendarByYear() {
        insertOneWeek();
        // 用周一作为样例检查点
        Date sampleDate = monday;

        int before = xxgkWorkCalendarMapper.selectXxgkWorkCalendarByYear(2026).size();
        Assert.assertTrue("删除前应有至少7条2026年日历", before >= 7);

        // 删除前验证样例日期
        XxgkWorkCalendar beforeCal = xxgkWorkCalendarMapper.selectXxgkWorkCalendarByDateIncludeDeleted(sampleDate);
        Assert.assertEquals("删除前 deletedFlg 应为0", Integer.valueOf(0), beforeCal.getDeletedFlg());

        int deleted = xxgkWorkCalendarMapper.deleteXxgkWorkCalendarByYear(2026, "admin");
        Assert.assertTrue("按年份删除应至少7条", deleted >= 7);

        int after = xxgkWorkCalendarMapper.selectXxgkWorkCalendarByYear(2026).size();
        Assert.assertEquals("删除后常规查询应剩0条", 0, after);

        // 验证样例日期IncludeDeleted：deletedFlg=1，deletedAt不为空
        XxgkWorkCalendar record = xxgkWorkCalendarMapper.selectXxgkWorkCalendarByDateIncludeDeleted(sampleDate);
        Assert.assertNotNull("按年份删除后，IncludeDeleted仍能查到样例日期记录", record);
        Assert.assertEquals("按年份删除后 deletedFlg 应为1", Integer.valueOf(1), record.getDeletedFlg());
        Assert.assertNotNull("按年份删除后 deletedAt 应不为空", record.getDeletedAt());

        System.out.println("按年份删除工作日历验证通过，含deletedFlg/deletedAt字段检查");
    }
}
