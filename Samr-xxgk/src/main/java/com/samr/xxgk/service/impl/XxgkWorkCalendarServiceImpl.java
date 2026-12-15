package com.samr.xxgk.service.impl;

import com.samr.common.utils.DateUtils;
import com.samr.xxgk.domain.XxgkWorkCalendar;
import com.samr.xxgk.mapper.XxgkWorkCalendarMapper;
import com.samr.xxgk.service.IXxgkWorkCalendarService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

/**
 * 工作日历表 Service业务层处理
 *
 * @author samr
 */
@Service
public class XxgkWorkCalendarServiceImpl implements IXxgkWorkCalendarService {

    /** 工作时间区间（含端点）：08:00 - 17:00（政府机关标准工作时间） */
    private static final LocalTime WORK_START = LocalTime.of(8, 0);
    private static final LocalTime WORK_END = LocalTime.of(17, 0);

    @Autowired
    private XxgkWorkCalendarMapper xxgkWorkCalendarMapper;

    @Override
    public XxgkWorkCalendar selectXxgkWorkCalendarByDate(Date calendarDate) {
        return xxgkWorkCalendarMapper.selectXxgkWorkCalendarByDate(calendarDate);
    }

    @Override
    public List<XxgkWorkCalendar> selectXxgkWorkCalendarList(XxgkWorkCalendar xxgkWorkCalendar) {
        return xxgkWorkCalendarMapper.selectXxgkWorkCalendarList(xxgkWorkCalendar);
    }

    @Override
    public List<XxgkWorkCalendar> selectXxgkWorkCalendarByYear(Integer year) {
        return xxgkWorkCalendarMapper.selectXxgkWorkCalendarByYear(year);
    }

    @Override
    public List<XxgkWorkCalendar> selectXxgkWorkCalendarByYearMonth(Integer year, Integer month) {
        return xxgkWorkCalendarMapper.selectXxgkWorkCalendarByYearMonth(year, month);
    }

    @Override
    public int countWorkdaysBetween(Date startDate, Date endDate) {
        return xxgkWorkCalendarMapper.countWorkdaysBetween(startDate, endDate);
    }

    @Override
    public List<Date> selectWorkdaysBetween(Date startDate, Date endDate) {
        return xxgkWorkCalendarMapper.selectWorkdaysBetween(startDate, endDate);
    }

    @Override
    public Date calculateDeadlineByWorkdays(Date startDate, Integer workdays) {
        return xxgkWorkCalendarMapper.calculateDeadlineByWorkdays(startDate, workdays);
    }

    @Override
    public Date findWorkdayAfter(Date startDate, Integer workdays) {
        return xxgkWorkCalendarMapper.findWorkdayAfter(startDate, workdays);
    }

    @Override
    public boolean isWorkday(Date date) {
        XxgkWorkCalendar calendar = xxgkWorkCalendarMapper.selectXxgkWorkCalendarByDate(date);
        if (calendar == null) {
            Calendar cal = Calendar.getInstance();
            cal.setTime(date);
            int dayOfWeek = cal.get(Calendar.DAY_OF_WEEK);
            return dayOfWeek != Calendar.SATURDAY && dayOfWeek != Calendar.SUNDAY;
        }
        return calendar.getIsWorkday() != null && calendar.getIsWorkday() == 1;
    }

    @Override
    public boolean isWithinWorkingHours(Date date) {
        if (date == null) {
            return false;
        }
        // 第一层判断：是否为工作日（优先读取工作日历表，含节假日与周末）
        if (!isWorkday(date)) {
            return false;
        }
        // 第二层判断：时刻是否落在标准工作区间 [08:00, 17:00]，含端点
        LocalTime lt = date.toInstant().atZone(ZoneId.systemDefault()).toLocalTime();
        return !lt.isBefore(WORK_START) && !lt.isAfter(WORK_END);
    }

    @Override
    public int insertXxgkWorkCalendar(XxgkWorkCalendar xxgkWorkCalendar) {
        xxgkWorkCalendar.setCreateTime(DateUtils.getNowDate());
        if (xxgkWorkCalendar.getIsWorkday() == null) {
            xxgkWorkCalendar.setIsWorkday(1);
        }
        if (xxgkWorkCalendar.getDateType() == null) {
            xxgkWorkCalendar.setDateType("WORKDAY");
        }
        if (xxgkWorkCalendar.getDeletedFlg() == null) {
            xxgkWorkCalendar.setDeletedFlg(0);
        }
        enrichCalendarFields(xxgkWorkCalendar);
        return xxgkWorkCalendarMapper.insertXxgkWorkCalendar(xxgkWorkCalendar);
    }

    @Override
    public int batchInsertXxgkWorkCalendar(List<XxgkWorkCalendar> list) {
        if (list == null || list.isEmpty()) {
            return 0;
        }
        for (XxgkWorkCalendar calendar : list) {
            calendar.setCreateTime(DateUtils.getNowDate());
            if (calendar.getIsWorkday() == null) {
                calendar.setIsWorkday(1);
            }
            if (calendar.getDateType() == null) {
                calendar.setDateType("WORKDAY");
            }
            if (calendar.getDeletedFlg() == null) {
                calendar.setDeletedFlg(0);
            }
            enrichCalendarFields(calendar);
        }
        return xxgkWorkCalendarMapper.batchInsertXxgkWorkCalendar(list);
    }

    @Override
    public int updateXxgkWorkCalendar(XxgkWorkCalendar xxgkWorkCalendar) {
        xxgkWorkCalendar.setUpdateTime(DateUtils.getNowDate());
        enrichCalendarFields(xxgkWorkCalendar);
        return xxgkWorkCalendarMapper.updateXxgkWorkCalendar(xxgkWorkCalendar);
    }

    @Override
    public int deleteXxgkWorkCalendarByDate(Date calendarDate, String updateBy) {
        return xxgkWorkCalendarMapper.deleteXxgkWorkCalendarByDate(calendarDate, updateBy);
    }

    @Override
    public int deleteXxgkWorkCalendarByDates(Date[] calendarDates, String updateBy) {
        return xxgkWorkCalendarMapper.deleteXxgkWorkCalendarByDates(calendarDates, updateBy);
    }

    @Override
    public int deleteXxgkWorkCalendarByYear(Integer year, String updateBy) {
        return xxgkWorkCalendarMapper.deleteXxgkWorkCalendarByYear(year, updateBy);
    }

    @Override
    public boolean checkDateNotExists(Date calendarDate) {
        int count = xxgkWorkCalendarMapper.checkDateExists(calendarDate);
        return count == 0;
    }

    private void enrichCalendarFields(XxgkWorkCalendar calendar) {
        if (calendar.getCalendarDate() != null) {
            Calendar cal = Calendar.getInstance();
            cal.setTime(calendar.getCalendarDate());

            if (calendar.getCalendarYear() == null) {
                calendar.setCalendarYear(cal.get(Calendar.YEAR));
            }
            if (calendar.getCalendarMonth() == null) {
                calendar.setCalendarMonth(cal.get(Calendar.MONTH) + 1);
            }
            if (calendar.getWeekday() == null) {
                int dayOfWeek = cal.get(Calendar.DAY_OF_WEEK);
                int weekday = dayOfWeek == Calendar.SUNDAY ? 7 : dayOfWeek - 1;
                calendar.setWeekday(weekday);
            }
        }
    }
}
