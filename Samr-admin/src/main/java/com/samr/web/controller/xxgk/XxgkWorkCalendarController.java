package com.samr.web.controller.xxgk;

import com.samr.common.annotation.Log;
import com.samr.common.core.controller.BaseController;
import com.samr.common.core.domain.AjaxResult;
import com.samr.common.core.page.TableDataInfo;
import com.samr.common.enums.BusinessType;
import com.samr.common.utils.SecurityUtils;
import com.samr.common.utils.poi.ExcelUtil;
import com.samr.xxgk.domain.XxgkWorkCalendar;
import com.samr.xxgk.service.IXxgkWorkCalendarService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletResponse;
import java.util.Date;
import java.util.List;

/**
 * 工作日历Controller
 *
 * @author samr
 */
@RestController
@RequestMapping("/xxgk/workCalendar")
public class XxgkWorkCalendarController extends BaseController {

    @Autowired
    private IXxgkWorkCalendarService xxgkWorkCalendarService;

    /**
     * 月度全量查询（日历网格消费整月 28~31 行，一次返回，不做分页）
     * 20261121 去掉 startPage()：日历页面按年月过滤后最多 31 行且需整月渲染，分页截断会导致格子无标记
     */
    @PreAuthorize("@ss.hasPermi('xxgk:workCalendar:list')")
    @GetMapping("/list")
    public TableDataInfo list(XxgkWorkCalendar xxgkWorkCalendar) {
        List<XxgkWorkCalendar> list = xxgkWorkCalendarService.selectXxgkWorkCalendarList(xxgkWorkCalendar);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('xxgk:workCalendar:export')")
    @Log(title = "工作日历", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, XxgkWorkCalendar xxgkWorkCalendar) {
        List<XxgkWorkCalendar> list = xxgkWorkCalendarService.selectXxgkWorkCalendarList(xxgkWorkCalendar);
        ExcelUtil<XxgkWorkCalendar> util = new ExcelUtil<XxgkWorkCalendar>(XxgkWorkCalendar.class);
        util.exportExcel(response, list, "工作日历数据");
    }

    @PreAuthorize("@ss.hasPermi('xxgk:workCalendar:query')")
    @GetMapping(value = "/date/{calendarDate}")
    public AjaxResult getByDate(@PathVariable("calendarDate") @DateTimeFormat(pattern = "yyyy-MM-dd") Date calendarDate) {
        return AjaxResult.success(xxgkWorkCalendarService.selectXxgkWorkCalendarByDate(calendarDate));
    }

    @PreAuthorize("@ss.hasPermi('xxgk:workCalendar:query')")
    @GetMapping("/year/{year}")
    public AjaxResult getByYear(@PathVariable("year") Integer year) {
        List<XxgkWorkCalendar> list = xxgkWorkCalendarService.selectXxgkWorkCalendarByYear(year);
        return AjaxResult.success(list);
    }

    @PreAuthorize("@ss.hasPermi('xxgk:workCalendar:query')")
    @GetMapping("/year/{year}/month/{month}")
    public AjaxResult getByYearMonth(@PathVariable("year") Integer year, @PathVariable("month") Integer month) {
        List<XxgkWorkCalendar> list = xxgkWorkCalendarService.selectXxgkWorkCalendarByYearMonth(year, month);
        return AjaxResult.success(list);
    }

    @PreAuthorize("@ss.hasPermi('xxgk:workCalendar:query')")
    @GetMapping("/isWorkday")
    public AjaxResult checkIsWorkday(@RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") Date date) {
        boolean isWorkday = xxgkWorkCalendarService.isWorkday(date);
        return AjaxResult.success("查询成功", isWorkday);
    }

    @PreAuthorize("@ss.hasPermi('xxgk:workCalendar:query')")
    @GetMapping("/countWorkdays")
    public AjaxResult countWorkdays(@RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") Date startDate,
                                    @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") Date endDate) {
        int count = xxgkWorkCalendarService.countWorkdaysBetween(startDate, endDate);
        return AjaxResult.success("查询成功", count);
    }

    @PreAuthorize("@ss.hasPermi('xxgk:workCalendar:query')")
    @GetMapping("/calculateDeadline")
    public AjaxResult calculateDeadline(@RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") Date startDate,
                                        @RequestParam Integer workdays) {
        Date deadline = xxgkWorkCalendarService.calculateDeadlineByWorkdays(startDate, workdays);
        return AjaxResult.success("计算成功", deadline);
    }

    @PreAuthorize("@ss.hasPermi('xxgk:workCalendar:add')")
    @Log(title = "工作日历", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody XxgkWorkCalendar xxgkWorkCalendar) {
        if (!xxgkWorkCalendarService.checkDateNotExists(xxgkWorkCalendar.getCalendarDate())) {
            return AjaxResult.error("新增工作日历失败，日期已存在");
        }
        return toAjax(xxgkWorkCalendarService.insertXxgkWorkCalendar(xxgkWorkCalendar));
    }

    @PreAuthorize("@ss.hasPermi('xxgk:workCalendar:add')")
    @Log(title = "工作日历", businessType = BusinessType.INSERT)
    @PostMapping("/batch")
    public AjaxResult batchAdd(@RequestBody List<XxgkWorkCalendar> list) {
        return toAjax(xxgkWorkCalendarService.batchInsertXxgkWorkCalendar(list));
    }

    @PreAuthorize("@ss.hasPermi('xxgk:workCalendar:edit')")
    @Log(title = "工作日历", businessType = BusinessType.UPDATE)
    @PostMapping("/update")
    public AjaxResult edit(@RequestBody XxgkWorkCalendar xxgkWorkCalendar) {
        return toAjax(xxgkWorkCalendarService.updateXxgkWorkCalendar(xxgkWorkCalendar));
    }

    @PreAuthorize("@ss.hasPermi('xxgk:workCalendar:remove')")
    @Log(title = "工作日历", businessType = BusinessType.DELETE)
    @PostMapping("/dates")
    public AjaxResult removeByDates(@RequestBody Date[] calendarDates) {
        return toAjax(xxgkWorkCalendarService.deleteXxgkWorkCalendarByDates(calendarDates, SecurityUtils.getUsername()));
    }

    @PreAuthorize("@ss.hasPermi('xxgk:workCalendar:remove')")
    @Log(title = "工作日历", businessType = BusinessType.DELETE)
    @PostMapping("/year/{year}")
    public AjaxResult removeByYear(@PathVariable("year") Integer year) {
        return toAjax(xxgkWorkCalendarService.deleteXxgkWorkCalendarByYear(year, SecurityUtils.getUsername()));
    }

    @PreAuthorize("@ss.hasPermi('xxgk:workCalendar:query')")
    @GetMapping("/checkDateExists")
    public AjaxResult checkDateExists(@RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") Date calendarDate) {
        return AjaxResult.success(xxgkWorkCalendarService.checkDateNotExists(calendarDate));
    }
}
