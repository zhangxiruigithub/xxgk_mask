package com.samr.web.controller.xxgk;

import com.samr.common.core.controller.BaseController;
import com.samr.common.core.domain.AjaxResult;
import com.samr.common.core.page.TableDataInfo;
import com.samr.common.utils.SecurityUtils;
import com.samr.xxgk.domain.XxgkBizOper;
import com.samr.xxgk.dto.XxgkBizOperDto;
import com.samr.xxgk.service.IXxgkBizOperService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/xxgk/bizOper")
public class XxgkBizOperController extends BaseController {

    @Autowired
    private IXxgkBizOperService bizOperService;

    @GetMapping("/list")
    public TableDataInfo list(XxgkBizOperDto query) {
        return getDataTable(bizOperService.selectList(query));
    }

    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id) {
        return AjaxResult.success(bizOperService.selectById(id));
    }

    @GetMapping("/applyNo/{applyNo}")
    public AjaxResult getByApplyNo(@PathVariable String applyNo) {
        List<XxgkBizOper> list = bizOperService.selectByApplyNo(applyNo);
        return AjaxResult.success(list);
    }

    @GetMapping("/orderNo/{orderNo}")
    public AjaxResult getByOrderNo(@PathVariable String orderNo) {
        List<XxgkBizOper> list = bizOperService.selectByOrderNo(orderNo);
        return AjaxResult.success(list);
    }

    @PostMapping
    public AjaxResult add(@RequestBody XxgkBizOper entity) {
        Long id = bizOperService.insert(entity);
        return AjaxResult.success(id);
    }

    @PostMapping("/update")
    public AjaxResult edit(@RequestBody XxgkBizOper entity) {
        return toAjax(bizOperService.update(entity));
    }

    @PostMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(bizOperService.deleteByIds(ids, SecurityUtils.getUsername()));
    }
}