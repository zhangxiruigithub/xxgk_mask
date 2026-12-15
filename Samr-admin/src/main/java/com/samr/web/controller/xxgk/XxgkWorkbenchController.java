package com.samr.web.controller.xxgk;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.samr.common.annotation.Log;
import com.samr.common.core.controller.BaseController;
import com.samr.common.core.domain.AjaxResult;
import com.samr.common.core.page.TableDataInfo;
import com.samr.common.enums.BusinessType;
import com.samr.xxgk.domain.XxgkApply;
import com.samr.xxgk.domain.vo.XxgkApplyWorkbenchVO;
import com.samr.xxgk.service.IXxgkWorkbenchService;

/**
 * 工作台 Controller
 * 工作台为复合视图，聚合申请受理单、办理单、附件信息
 *
 * @author samr
 */
@RestController
@RequestMapping("/xxgk/workbench")
public class XxgkWorkbenchController extends BaseController
{
    @Autowired
    private IXxgkWorkbenchService xxgkWorkbenchService;

    /**
     * 查询工作台列表（分页）
     * 支持applyNo模糊查询、applicantType筛选、dayType工作阶段筛选
     */
    @PreAuthorize("@ss.hasPermi('xxgk:workbench:list')")
    @GetMapping("/list")
    public TableDataInfo list(XxgkApplyWorkbenchVO xxgkApply)
    {
        startPage();
        List<XxgkApplyWorkbenchVO> list = xxgkWorkbenchService.selectWorkbenchList(xxgkApply);
        return getDataTable(list);
    }

    /**
     * 工作台统计：全量未办结申请的多维度分组计数（与列表独立的接口，不走分页）
     * 统计口径：V_XXGK_WORKBENCH 视图 + APPLY_STATUS != 'FINISHED'
     * stat-card 所需全部 key：INPUT/SUBMITTED/WAIT_TRANSFER/TRANSFERRED/ABOUT_EXPIRE/EXPIRED/SUPPLEMENT/CONSULTING/9/1
     */
    @PreAuthorize("@ss.hasPermi('xxgk:workbench:list')")
    @GetMapping("/stat")
    public AjaxResult stat(XxgkApplyWorkbenchVO xxgkApply)
    {
        Map<String, Integer> statCounts = xxgkWorkbenchService.selectStatCounts(xxgkApply);
        return AjaxResult.success(statCounts);
    }

    /**
     * 获取工作台详细信息（含申请人信息、关联办理单信息、附件列表）
     */
    @PreAuthorize("@ss.hasPermi('xxgk:workbench:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return AjaxResult.success(xxgkWorkbenchService.selectWorkbenchById(id));
    }

    /**
     * 修改工作台（仅备注、答复方式等补充字段）
     */
    @PreAuthorize("@ss.hasPermi('xxgk:workbench:edit')")
    @Log(title = "工作台", businessType = BusinessType.UPDATE)
    @PostMapping("/update")
    public AjaxResult edit(@RequestBody XxgkApply xxgkApply)
    {
        return toAjax(xxgkWorkbenchService.updateWorkbench(xxgkApply));
    }
}
