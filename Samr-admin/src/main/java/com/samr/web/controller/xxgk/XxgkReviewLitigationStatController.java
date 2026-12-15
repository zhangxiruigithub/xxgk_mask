package com.samr.web.controller.xxgk;

import com.samr.common.annotation.Log;
import com.samr.common.core.controller.BaseController;
import com.samr.common.core.domain.AjaxResult;
import com.samr.common.core.page.TableDataInfo;
import com.samr.common.enums.BusinessType;
import com.samr.common.utils.SecurityUtils;
import com.samr.common.utils.poi.ExcelUtil;
import com.samr.xxgk.domain.XxgkReviewLitigationStat;
import com.samr.xxgk.service.IXxgkReviewLitigationStatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * 复议诉讼统计Controller
 *
 * @author samr
 */
@RestController
@RequestMapping("/xxgk/reviewLitigationStat")
public class XxgkReviewLitigationStatController extends BaseController {

    @Autowired
    private IXxgkReviewLitigationStatService xxgkReviewLitigationStatService;

    @PreAuthorize("@ss.hasPermi('xxgk:reviewLitigationStat:list')")
    @GetMapping("/list")
    public TableDataInfo list(XxgkReviewLitigationStat xxgkReviewLitigationStat) {
        startPage();
        List<XxgkReviewLitigationStat> list = xxgkReviewLitigationStatService.selectXxgkReviewLitigationStatList(xxgkReviewLitigationStat);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('xxgk:reviewLitigationStat:export')")
    @Log(title = "复议诉讼统计", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, XxgkReviewLitigationStat xxgkReviewLitigationStat) {
        List<XxgkReviewLitigationStat> list = xxgkReviewLitigationStatService.selectXxgkReviewLitigationStatList(xxgkReviewLitigationStat);
        ExcelUtil<XxgkReviewLitigationStat> util = new ExcelUtil<XxgkReviewLitigationStat>(XxgkReviewLitigationStat.class);
        util.exportExcel(response, list, "复议诉讼统计数据");
    }

    @PreAuthorize("@ss.hasPermi('xxgk:reviewLitigationStat:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id) {
        return AjaxResult.success(xxgkReviewLitigationStatService.selectXxgkReviewLitigationStatById(id));
    }

    @PreAuthorize("@ss.hasPermi('xxgk:reviewLitigationStat:query')")
    @GetMapping(value = "/periodCode/{statPeriodCode}")
    public AjaxResult getByPeriodCode(@PathVariable("statPeriodCode") String statPeriodCode) {
        return AjaxResult.success(xxgkReviewLitigationStatService.selectXxgkReviewLitigationStatByPeriodCode(statPeriodCode));
    }

    @PreAuthorize("@ss.hasPermi('xxgk:reviewLitigationStat:add')")
    @Log(title = "复议诉讼统计", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody XxgkReviewLitigationStat xxgkReviewLitigationStat) {
        if (!xxgkReviewLitigationStatService.checkStatPeriodCodeUnique(xxgkReviewLitigationStat.getStatPeriodCode())) {
            return AjaxResult.error("新增统计记录'" + xxgkReviewLitigationStat.getStatPeriodCode() + "'失败，周期编码已存在");
        }
        xxgkReviewLitigationStat.setInputUserId(getLoginUser().getUserId().toString());
        xxgkReviewLitigationStat.setInputUserName(getLoginUser().getUser().getNickName());
        return toAjax(xxgkReviewLitigationStatService.insertXxgkReviewLitigationStat(xxgkReviewLitigationStat));
    }

    @PreAuthorize("@ss.hasPermi('xxgk:reviewLitigationStat:edit')")
    @Log(title = "复议诉讼统计", businessType = BusinessType.UPDATE)
    @PostMapping("/update")
    public AjaxResult edit(@RequestBody XxgkReviewLitigationStat xxgkReviewLitigationStat) {
        return toAjax(xxgkReviewLitigationStatService.updateXxgkReviewLitigationStat(xxgkReviewLitigationStat));
    }

    @PreAuthorize("@ss.hasPermi('xxgk:reviewLitigationStat:remove')")
    @Log(title = "复议诉讼统计", businessType = BusinessType.DELETE)
    @PostMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(xxgkReviewLitigationStatService.deleteXxgkReviewLitigationStatByIds(ids, SecurityUtils.getUsername()));
    }

    @PreAuthorize("@ss.hasPermi('xxgk:reviewLitigationStat:query')")
    @GetMapping("/checkPeriodCodeUnique")
    public AjaxResult checkPeriodCodeUnique(@RequestParam String statPeriodCode) {
        return AjaxResult.success(xxgkReviewLitigationStatService.checkStatPeriodCodeUnique(statPeriodCode));
    }
}
