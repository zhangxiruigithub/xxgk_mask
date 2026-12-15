package com.samr.xxgk.service;

import com.samr.xxgk.domain.XxgkWorkCalendar;
import com.samr.xxgk.mapper.XxgkWorkCalendarMapper;
import com.samr.xxgk.service.impl.XxgkWorkCalendarServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

/**
 * ============================================================================
 * XxgkWorkCalendarServiceImpl 单元测试
 * ============================================================================
 * 对应源码：Samr-xxgk/src/main/java/com/samr/xxgk/service/impl/XxgkWorkCalendarServiceImpl.java
 * Mapper 依赖：XxgkWorkCalendarMapper
 * 核心业务：工作日历表 CRUD + insert 自动填默认值(isWorkday/dateType/deletedFlg)
 *           + enrichCalendarFields 自动从 calendarDate 推算年月日星期
 *           + isWorkday 兜底(日历表查不到时用周六周日判断)
 *           + isWithinWorkingHours(先工作日再 08:00-17:00)
 * ============================================================================
 */
@ExtendWith(MockitoExtension.class)
class XxgkWorkCalendarServiceImplTest {

    @Mock
    private XxgkWorkCalendarMapper mapper;

    @InjectMocks
    private XxgkWorkCalendarServiceImpl calendarService;

    private SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");

    private Date date(String str) {
        try {
            return sdf.parse(str);
        } catch (ParseException e) {
            throw new RuntimeException(e);
        }
    }

    private XxgkWorkCalendar createCalendar(Date d, int isWorkday) {
        XxgkWorkCalendar c = new XxgkWorkCalendar();
        c.setCalendarDate(d);
        c.setIsWorkday(isWorkday);
        c.setDateType("WORKDAY");
        return c;
    }

    /* ====================== CRUD 查询 ====================== */

    @Test
    @DisplayName("selectXxgkWorkCalendarByDate - 存在记录")
    void testSelectByDate_Exists() {
        Date d = date("2026-10-15");
        XxgkWorkCalendar c = createCalendar(d, 1);
        when(mapper.selectXxgkWorkCalendarByDate(d)).thenReturn(c);

        XxgkWorkCalendar result = calendarService.selectXxgkWorkCalendarByDate(d);
        assertNotNull(result);
        assertEquals(Integer.valueOf(1), result.getIsWorkday());
    }

    @Test
    @DisplayName("selectXxgkWorkCalendarByDate - 不存在返回 null")
    void testSelectByDate_NotExists() {
        Date d = date("2099-01-01");
        when(mapper.selectXxgkWorkCalendarByDate(d)).thenReturn(null);

        XxgkWorkCalendar result = calendarService.selectXxgkWorkCalendarByDate(d);
        assertNull(result);
    }

    @Test
    @DisplayName("selectXxgkWorkCalendarList - 有数据")
    void testSelectList_WithData() {
        List<XxgkWorkCalendar> list = Arrays.asList(createCalendar(date("2026-10-14"), 1), createCalendar(date("2026-10-15"), 0));
        when(mapper.selectXxgkWorkCalendarList(any(XxgkWorkCalendar.class))).thenReturn(list);

        List<XxgkWorkCalendar> result = calendarService.selectXxgkWorkCalendarList(new XxgkWorkCalendar());
        assertEquals(2, result.size());
    }

    @Test
    @DisplayName("selectXxgkWorkCalendarByYear - 有数据")
    void testSelectByYear() {
        List<XxgkWorkCalendar> list = Collections.singletonList(createCalendar(date("2026-10-01"), 1));
        when(mapper.selectXxgkWorkCalendarByYear(2026)).thenReturn(list);

        List<XxgkWorkCalendar> result = calendarService.selectXxgkWorkCalendarByYear(2026);
        assertEquals(1, result.size());
        verify(mapper).selectXxgkWorkCalendarByYear(2026);
    }

    @Test
    @DisplayName("selectXxgkWorkCalendarByYearMonth - 有数据")
    void testSelectByYearMonth() {
        List<XxgkWorkCalendar> list = Collections.singletonList(createCalendar(date("2026-10-15"), 1));
        when(mapper.selectXxgkWorkCalendarByYearMonth(2026, 10)).thenReturn(list);

        List<XxgkWorkCalendar> result = calendarService.selectXxgkWorkCalendarByYearMonth(2026, 10);
        assertEquals(1, result.size());
        verify(mapper).selectXxgkWorkCalendarByYearMonth(2026, 10);
    }

    /* ====================== 统计/计算方法 ====================== */

    @Test
    @DisplayName("countWorkdaysBetween - 委托 mapper")
    void testCountWorkdaysBetween() {
        Date start = date("2026-10-01");
        Date end = date("2026-10-31");
        when(mapper.countWorkdaysBetween(start, end)).thenReturn(22);

        int count = calendarService.countWorkdaysBetween(start, end);
        assertEquals(22, count);
    }

    @Test
    @DisplayName("selectWorkdaysBetween - 委托 mapper")
    void testSelectWorkdaysBetween() {
        Date start = date("2026-10-01");
        Date end = date("2026-10-07");
        List<Date> workdays = Arrays.asList(date("2026-10-01"), date("2026-10-02"), date("2026-10-05"), date("2026-10-06"), date("2026-10-07"));
        when(mapper.selectWorkdaysBetween(start, end)).thenReturn(workdays);

        List<Date> result = calendarService.selectWorkdaysBetween(start, end);
        assertEquals(5, result.size());
    }

    @Test
    @DisplayName("calculateDeadlineByWorkdays - 委托 mapper")
    void testCalculateDeadlineByWorkdays() {
        Date start = date("2026-10-01");
        when(mapper.calculateDeadlineByWorkdays(start, 15)).thenReturn(date("2026-10-22"));

        Date result = calendarService.calculateDeadlineByWorkdays(start, 15);
        assertEquals(date("2026-10-22"), result);
    }

    @Test
    @DisplayName("findWorkdayAfter - 委托 mapper")
    void testFindWorkdayAfter() {
        Date base = date("2026-10-01");
        when(mapper.findWorkdayAfter(base, 3)).thenReturn(date("2026-10-06"));

        Date result = calendarService.findWorkdayAfter(base, 3);
        assertEquals(date("2026-10-06"), result);
    }

    /* ====================== isWorkday ====================== */

    @Test
    @DisplayName("isWorkday - 日历表记录 isWorkday=1 返回 true")
    void testIsWorkday_FromCalendar_True() {
        Date d = date("2026-10-15");
        XxgkWorkCalendar c = createCalendar(d, 1);
        when(mapper.selectXxgkWorkCalendarByDate(d)).thenReturn(c);

        assertTrue(calendarService.isWorkday(d));
    }

    @Test
    @DisplayName("isWorkday - 日历表记录 isWorkday=0 返回 false")
    void testIsWorkday_FromCalendar_False() {
        Date d = date("2026-10-01");
        XxgkWorkCalendar c = createCalendar(d, 0);
        when(mapper.selectXxgkWorkCalendarByDate(d)).thenReturn(c);

        assertFalse(calendarService.isWorkday(d));
    }

    @Test
    @DisplayName("isWorkday - 日历表无记录，周一到周五兜底返回 true")
    void testIsWorkday_Fallback_Weekday() {
        // 2026-10-15 是周四
        Date thur = date("2026-10-15");
        when(mapper.selectXxgkWorkCalendarByDate(thur)).thenReturn(null);

        assertTrue(calendarService.isWorkday(thur));
    }

    @Test
    @DisplayName("isWorkday - 日历表无记录，周六兜底返回 false")
    void testIsWorkday_Fallback_Saturday() {
        // 2026-10-17 是周六
        Date sat = date("2026-10-17");
        when(mapper.selectXxgkWorkCalendarByDate(sat)).thenReturn(null);

        assertFalse(calendarService.isWorkday(sat));
    }

    @Test
    @DisplayName("isWorkday - 日历表无记录，周日兜底返回 false")
    void testIsWorkday_Fallback_Sunday() {
        // 2026-10-18 是周日
        Date sun = date("2026-10-18");
        when(mapper.selectXxgkWorkCalendarByDate(sun)).thenReturn(null);

        assertFalse(calendarService.isWorkday(sun));
    }

    /* ====================== isWithinWorkingHours ====================== */

    @Test
    @DisplayName("isWithinWorkingHours - null 日期返回 false")
    void testIsWithinWorkingHours_NullDate() {
        assertFalse(calendarService.isWithinWorkingHours(null));
    }

    @Test
    @DisplayName("isWithinWorkingHours - 非工作日（周日）返回 false")
    void testIsWithinWorkingHours_NotWorkday() {
        // 2026-10-18 是周日，且日历表没记录（兜底逻辑）
        Date sun = date("2026-10-18");
        when(mapper.selectXxgkWorkCalendarByDate(sun)).thenReturn(null);

        assertFalse(calendarService.isWithinWorkingHours(sun));
    }

    @Test
    @DisplayName("isWithinWorkingHours - 工作日 + 09:00 返回 true（在区间内）")
    void testIsWithinWorkingHours_Workday_InHours() throws Exception {
        Date workdayMorning = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse("2026-10-15 09:00:00");
        XxgkWorkCalendar c = createCalendar(workdayMorning, 1);
        when(mapper.selectXxgkWorkCalendarByDate(any(Date.class))).thenReturn(c);

        assertTrue(calendarService.isWithinWorkingHours(workdayMorning));
    }

    @Test
    @DisplayName("isWithinWorkingHours - 工作日 + 07:59 返回 false（早于 08:00）")
    void testIsWithinWorkingHours_Workday_BeforeHours() throws Exception {
        Date before = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse("2026-10-15 07:59:59");
        XxgkWorkCalendar c = createCalendar(before, 1);
        when(mapper.selectXxgkWorkCalendarByDate(any(Date.class))).thenReturn(c);

        assertFalse(calendarService.isWithinWorkingHours(before));
    }

    @Test
    @DisplayName("isWithinWorkingHours - 工作日 + 17:00:00 返回 true（含端点）")
    void testIsWithinWorkingHours_Workday_BoundaryEnd() throws Exception {
        Date end = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse("2026-10-15 17:00:00");
        XxgkWorkCalendar c = createCalendar(end, 1);
        when(mapper.selectXxgkWorkCalendarByDate(any(Date.class))).thenReturn(c);

        assertTrue(calendarService.isWithinWorkingHours(end));
    }

    @Test
    @DisplayName("isWithinWorkingHours - 工作日 + 17:00:01 返回 false（晚于 17:00）")
    void testIsWithinWorkingHours_Workday_AfterHours() throws Exception {
        Date after = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse("2026-10-15 17:00:01");
        XxgkWorkCalendar c = createCalendar(after, 1);
        when(mapper.selectXxgkWorkCalendarByDate(any(Date.class))).thenReturn(c);

        assertFalse(calendarService.isWithinWorkingHours(after));
    }

    /* ====================== insert ====================== */

    @Test
    @DisplayName("insertXxgkWorkCalendar - 全字段为空时自动填默认值并推算年月日星期")
    void testInsert_AllDefaulted() {
        Date d = date("2026-10-15"); // 周四
        XxgkWorkCalendar c = new XxgkWorkCalendar();
        c.setCalendarDate(d);
        // isWorkday/dateType/deletedFlg/calendarYear/Month/Weekday 全不设

        when(mapper.insertXxgkWorkCalendar(any(XxgkWorkCalendar.class))).thenAnswer(inv -> {
            XxgkWorkCalendar arg = inv.getArgument(0);
            // 验证默认值
            assertEquals(Integer.valueOf(1), arg.getIsWorkday());
            assertEquals("WORKDAY", arg.getDateType());
            assertEquals(Integer.valueOf(0), arg.getDeletedFlg());
            assertNotNull(arg.getCreateTime());
            // 验证 enrichCalendarFields 推算
            assertEquals(Integer.valueOf(2026), arg.getCalendarYear());
            assertEquals(Integer.valueOf(10), arg.getCalendarMonth());
            assertEquals(Integer.valueOf(4), arg.getWeekday()); // 周四 = 4（周一=1, 周日=7）
            return 1;
        });

        int rows = calendarService.insertXxgkWorkCalendar(c);
        assertEquals(1, rows);
    }

    @Test
    @DisplayName("insertXxgkWorkCalendar - 已有 isWorkday/dateType 不被覆盖")
    void testInsert_PreserveExistingValues() {
        XxgkWorkCalendar c = new XxgkWorkCalendar();
        c.setCalendarDate(date("2026-01-01"));
        c.setIsWorkday(0);       // 元旦 = 休息日
        c.setDateType("HOLIDAY"); // 节假日类型
        c.setDeletedFlg(0);

        when(mapper.insertXxgkWorkCalendar(any())).thenReturn(1);

        int rows = calendarService.insertXxgkWorkCalendar(c);
        assertEquals(1, rows);
        verify(mapper).insertXxgkWorkCalendar(argThat(arg ->
            Integer.valueOf(0).equals(arg.getIsWorkday()) &&
            "HOLIDAY".equals(arg.getDateType())
        ));
    }

    @Test
    @DisplayName("insertXxgkWorkCalendar - calendarDate 为 null 时不报错，enrich 跳过")
    void testInsert_NullCalendarDate() {
        XxgkWorkCalendar c = new XxgkWorkCalendar();
        // 不设 calendarDate

        when(mapper.insertXxgkWorkCalendar(any())).thenReturn(1);

        assertDoesNotThrow(() -> calendarService.insertXxgkWorkCalendar(c));
    }

    /* ====================== batchInsert ====================== */

    @Test
    @DisplayName("batchInsertXxgkWorkCalendar - 空列表返回 0")
    void testBatchInsert_Empty() {
        assertEquals(0, calendarService.batchInsertXxgkWorkCalendar(Collections.emptyList()));
        verify(mapper, never()).batchInsertXxgkWorkCalendar(anyList());
    }

    @Test
    @DisplayName("batchInsertXxgkWorkCalendar - null 列表返回 0")
    void testBatchInsert_Null() {
        assertEquals(0, calendarService.batchInsertXxgkWorkCalendar(null));
    }

    @Test
    @DisplayName("batchInsertXxgkWorkCalendar - 循环填默认值并批量调用 mapper")
    void testBatchInsert_Normal() {
        XxgkWorkCalendar c1 = new XxgkWorkCalendar();
        c1.setCalendarDate(date("2026-10-14"));
        XxgkWorkCalendar c2 = new XxgkWorkCalendar();
        c2.setCalendarDate(date("2026-10-15"));

        when(mapper.batchInsertXxgkWorkCalendar(anyList())).thenAnswer(inv -> {
            @SuppressWarnings("unchecked")
            List<XxgkWorkCalendar> arg = inv.getArgument(0);
            assertEquals(2, arg.size());
            // 每条都填了默认值和 createTime
            for (XxgkWorkCalendar c : arg) {
                assertEquals(Integer.valueOf(1), c.getIsWorkday());
                assertEquals("WORKDAY", c.getDateType());
                assertNotNull(c.getCreateTime());
            }
            return 2;
        });

        int rows = calendarService.batchInsertXxgkWorkCalendar(Arrays.asList(c1, c2));
        assertEquals(2, rows);
        verify(mapper).batchInsertXxgkWorkCalendar(anyList());
    }

    /* ====================== update ====================== */

    @Test
    @DisplayName("updateXxgkWorkCalendar - 自动填 updateTime 并 enrichCalendarFields")
    void testUpdate() {
        XxgkWorkCalendar c = new XxgkWorkCalendar();
        c.setCalendarDate(date("2026-10-15"));
        when(mapper.updateXxgkWorkCalendar(any())).thenAnswer(inv -> {
            XxgkWorkCalendar arg = inv.getArgument(0);
            assertNotNull(arg.getUpdateTime());
            return 1;
        });

        int rows = calendarService.updateXxgkWorkCalendar(c);
        assertEquals(1, rows);
    }

    /* ====================== delete ====================== */

    @Test
    @DisplayName("deleteXxgkWorkCalendarByDate - 委托 mapper")
    void testDeleteByDate() {
        Date d = date("2026-10-15");
        when(mapper.deleteXxgkWorkCalendarByDate(d, "admin")).thenReturn(1);

        assertEquals(1, calendarService.deleteXxgkWorkCalendarByDate(d, "admin"));
    }

    @Test
    @DisplayName("deleteXxgkWorkCalendarByDates - 委托 mapper")
    void testDeleteByDates() {
        Date[] ds = {date("2026-10-14"), date("2026-10-15")};
        when(mapper.deleteXxgkWorkCalendarByDates(ds, "admin")).thenReturn(2);

        assertEquals(2, calendarService.deleteXxgkWorkCalendarByDates(ds, "admin"));
    }

    @Test
    @DisplayName("deleteXxgkWorkCalendarByYear - 委托 mapper")
    void testDeleteByYear() {
        when(mapper.deleteXxgkWorkCalendarByYear(2025, "admin")).thenReturn(250);

        assertEquals(250, calendarService.deleteXxgkWorkCalendarByYear(2025, "admin"));
    }

    /* ====================== checkDateNotExists ====================== */

    @Test
    @DisplayName("checkDateNotExists - mapper 返回 0 表示不存在 → true")
    void testCheckDateNotExists_NotExists() {
        Date d = date("2099-01-01");
        when(mapper.checkDateExists(d)).thenReturn(0);

        assertTrue(calendarService.checkDateNotExists(d));
    }

    @Test
    @DisplayName("checkDateNotExists - mapper 返回 1 表示已存在 → false")
    void testCheckDateNotExists_Exists() {
        Date d = date("2026-10-15");
        when(mapper.checkDateExists(d)).thenReturn(1);

        assertFalse(calendarService.checkDateNotExists(d));
    }
}
