package com.samr.xxgk.domain;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.samr.common.annotation.Excel;
import com.samr.common.core.domain.BaseEntity;
import lombok.Data;

import java.util.Date;

/**
 * 工作日历表
 * 
 * @author samr
 */
@Data
public class XxgkWorkCalendar extends BaseEntity {
    private static final long serialVersionUID = 1L;

    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "日历日期", width = 30, dateFormat = "yyyy-MM-dd")
    private Date calendarDate;

    @Excel(name = "是否工作日", readConverterExp = "1=是,0=否")
    private Integer isWorkday;

    @Excel(name = "日期类型")
    private String dateType;

    @Excel(name = "节假日名称")
    private String holidayName;

    @Excel(name = "日历年份")
    private Integer calendarYear;

    @Excel(name = "日历月份")
    private Integer calendarMonth;

    @Excel(name = "星期", readConverterExp = "1=周一,2=周二,3=周三,4=周四,5=周五,6=周六,7=周日")
    private Integer weekday;

    @Excel(name = "备注说明")
    private String remark;

    private Integer deletedFlg;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date deletedAt;
}
