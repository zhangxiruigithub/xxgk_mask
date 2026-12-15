package com.samr.web.controller.xxgk;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.samr.common.annotation.Log;
import com.samr.common.core.controller.BaseController;
import com.samr.common.core.domain.AjaxResult;
import com.samr.common.core.page.TableDataInfo;
import com.samr.common.enums.BusinessType;
import com.samr.common.utils.SecurityUtils;
import com.samr.xxgk.domain.XxgkAuditOperLog;
import com.samr.xxgk.service.IXxgkAuditOperLogService;

/**
 * 审计操作日志 Controller
 *
 * @author samr
 */
@RestController
@RequestMapping("/xxgk/auditOper")
public class XxgkAuditOperLogController extends BaseController
{
    @Autowired
    private IXxgkAuditOperLogService auditOperLogService;

    /**
     * 查询审计操作日志列表
     */
    @PreAuthorize("@ss.hasPermi('xxgk:auditOper:list')")
    @GetMapping("/list")
    public TableDataInfo list(XxgkAuditOperLog auditOperLog)
    {
        startPage();
        List<XxgkAuditOperLog> list = auditOperLogService.selectAuditOperLogList(auditOperLog);
        return getDataTable(list);
    }

    /**
     * 获取审计操作日志详细
     */
    @PreAuthorize("@ss.hasPermi('xxgk:auditOper:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return AjaxResult.success(auditOperLogService.selectAuditOperLogById(id));
    }

    /**
     * 删除审计操作日志
     */
    @PreAuthorize("@ss.hasPermi('xxgk:auditOper:remove')")
    @Log(title = "审计操作日志", businessType = BusinessType.DELETE)
    @PostMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(auditOperLogService.deleteAuditOperLogByIds(ids, SecurityUtils.getUsername()));
    }
}
