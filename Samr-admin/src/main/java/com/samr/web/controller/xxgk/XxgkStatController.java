package com.samr.web.controller.xxgk;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.samr.common.core.controller.BaseController;
import com.samr.common.core.domain.AjaxResult;
import com.samr.xxgk.service.IXxgkStatService;
import java.util.Calendar;

/**
 * 统计报表 Controller
 *
 * @author samr
 */
@RestController
@RequestMapping("/xxgk/stat")
public class XxgkStatController extends BaseController
{
    @Autowired
    private IXxgkStatService xxgkStatService;

    /**
     * 申请主体类型统计（饼图）
     * 前端参数: statYear(可选), statMonth(可选)
     */
    @PreAuthorize("@ss.hasPermi('xxgk:stat:list')")
    @GetMapping("/applicantType")
    public AjaxResult applicantType(@RequestParam(required = false) Integer statYear,
                                    @RequestParam(required = false) Integer statMonth)
    {
        return AjaxResult.success(xxgkStatService.statApplicantType(statYear, statMonth));
    }

    /**
     * 答复状态统计（饼图）
     * 前端参数: statYear(可选), statMonth(可选)
     */
    @PreAuthorize("@ss.hasPermi('xxgk:stat:list')")
    @GetMapping("/answerStatus")
    public AjaxResult answerStatus(@RequestParam(required = false) Integer statYear,
                                   @RequestParam(required = false) Integer statMonth)
    {
        return AjaxResult.success(xxgkStatService.statAnswerStatus(statYear, statMonth));
    }

    /**
     * 办理单按月统计（月度趋势 + 答复状态堆积）
     * 前端参数: startMonth / endMonth（可选，格式 "YYYY-MM"）
     * 默认最近 12 个月
     */
    @PreAuthorize("@ss.hasPermi('xxgk:stat:list')")
    @GetMapping("/monthlyApply")
    public AjaxResult monthlyApply(@RequestParam(required = false) String startMonth,
                                   @RequestParam(required = false) String endMonth)
    {
        // 默认区间: 最近 12 个月
        if (startMonth == null || endMonth == null) {
            Calendar cal = Calendar.getInstance();
            endMonth = String.format("%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1);
            cal.add(Calendar.MONTH, -11);
            startMonth = String.format("%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1);
        }
        return AjaxResult.success(xxgkStatService.statMonthlyApply(startMonth, endMonth));
    }

    /**
     * 用途类型按月统计（堆叠柱状）
     * 前端参数: statYear(可选，不传默认当年)
     */
    @PreAuthorize("@ss.hasPermi('xxgk:stat:list')")
    @GetMapping("/monthlyUsage")
    public AjaxResult monthlyUsage(@RequestParam(required = false) String startDate,
                                    @RequestParam(required = false) String endDate)
    {
        return AjaxResult.success(xxgkStatService.statMonthlyUsage(startDate, endDate));
    }

    /**
     * 申请主体 × 完成状态统计（堆积柱 + 双环形图共用）
     * 前端参数: startDate / endDate（可选，格式 "YYYY-MM-DD"）
     * 默认当年 1月1日 ~ 今天
     */
    @PreAuthorize("@ss.hasPermi('xxgk:stat:list')")
    @GetMapping("/subjectCompletion")
    public AjaxResult subjectCompletion(@RequestParam(required = false) String startDate,
                                        @RequestParam(required = false) String endDate)
    {
        if (startDate == null || endDate == null) {
            Calendar cal = Calendar.getInstance();
            endDate = String.format("%04d-%02d-%02d",
                    cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH));
            startDate = String.format("%04d-01-01", cal.get(Calendar.YEAR));
        }
        return AjaxResult.success(xxgkStatService.statSubjectCompletion(startDate, endDate));
    }

    /**
     * 获取信息方式按月统计（堆叠柱状）
     * 前端参数: statYear(可选，不传默认当年)
     */
    @PreAuthorize("@ss.hasPermi('xxgk:stat:list')")
    @GetMapping("/monthlyInfoFormat")
    public AjaxResult monthlyInfoFormat(@RequestParam(required = false) String startDate,
                                        @RequestParam(required = false) String endDate)
    {
        return AjaxResult.success(xxgkStatService.statMonthlyInfoFormat(startDate, endDate));
    }
}
