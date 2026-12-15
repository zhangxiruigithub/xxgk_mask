package com.samr.web.controller.xxgk;

import com.samr.common.annotation.Log;
import com.samr.common.annotation.RepeatSubmit;
import com.samr.common.core.domain.AjaxResult;
import com.samr.common.enums.BusinessType;
import com.samr.xxgk.domain.XxgkApply;
import com.samr.xxgk.dto.StateDispatchRequest;
import com.samr.xxgk.service.IXxgkApplyService;
import com.samr.xxgk.state.StateMachineDispatcher;
import com.samr.xxgk.state.TriggerContext;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

/**
 * 申请受理单通用操作入口Controller（用户侧+内网管理员操作按钮均通过此入口走状态机）
 *
 * 流程：前端传 eventCode(事件字典xxgk_oper_display.value)
 *    → Dispatcher.dispatch(eventCode, TriggerContext)
 *    → 查表找到对应Rule
 *    → evaluate() 校验前态
 *    → execute() 写库 + rebuildApplyAggregates 聚合
 *    → 返回 AjaxResult.success / 异常信息
 *
 * @author samr
 */
@Api(tags = "政府信息公开-状态机操作入口")
@RestController
@RequestMapping("/xxgk/state")
public class XxgkStateController extends XxgkBaseController
{
    @Autowired
    private StateMachineDispatcher dispatcher;

    @Autowired
    private IXxgkApplyService xxgkApplyService;

    /**
     * 内网/外网通用状态机触发入口
     *
     * @param request 操作请求（必填：eventCode、applyNo；按需填：orderNo、rejectReason、closeReason、remarkContent、publicDocNo、extraParams）
     * @return 成功：data=最新申请受理单对象(含APPLY_STATUS)；失败：msg=业务校验异常信息/系统异常
     */
    @ApiOperation("触发状态机变更（事件方式）")
    @PreAuthorize("@ss.hasPermi('xxgk:apply:edit') or @ss.hasPermi('xxgk:workbench:edit')")
    @Log(title = "状态机-业务操作", businessType = BusinessType.UPDATE)
    @RepeatSubmit(interval = 60000, message = "操作正在处理中，请勿重复提交（60秒内相同请求视为重复）")
    @PostMapping("/dispatch")
    public AjaxResult dispatch(
            @ApiParam("状态机操作请求") @Valid @RequestBody StateDispatchRequest request)
    {
        // 1) 组装当前用户（operatorId/operatorRole/operatorName 全部来自父类 XxgkBaseController）
        // 2) 组装 TriggerContext
        TriggerContext ctx = new TriggerContext();
        ctx.setApplyNo(request.getApplyNo());
        ctx.setOrderNo(request.getOrderNo());
        ctx.setOperatorId(getOperatorId());
        ctx.setOperatorName(getOperatorName());
        ctx.setOperatorRole(getXxgkRole());
        ctx.setOperatorIp(getOperatorIp());
        ctx.setRejectReason(request.getRejectReason());
        ctx.setCloseReason(request.getCloseReason());
        ctx.setRemarkContent(request.getRemarkContent());
        ctx.setPublicDocNo(request.getPublicDocNo());
        ctx.setExtraParams(request.getExtraParams());

        // 3) 调状态机（推荐使用字符串重载，前端直接传字典 xxgk_oper_display 的 value）
        dispatcher.dispatch(request.getEventCode(), ctx);

        // 4) 返回最新的申请受理单对象（前端直接刷新页面展示新状态）
        XxgkApply latest = xxgkApplyService.selectXxgkApplyByApplyNo(request.getApplyNo());
        return AjaxResult.success(latest);
    }
}
