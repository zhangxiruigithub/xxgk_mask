package com.samr.web.controller.xxgk;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.samr.common.annotation.Log;
import com.samr.common.core.controller.BaseController;
import com.samr.common.core.domain.AjaxResult;
import com.samr.common.core.page.TableDataInfo;
import com.samr.common.enums.BusinessType;
import com.samr.common.utils.SecurityUtils;
import com.samr.xxgk.domain.XxgkUser;
import com.samr.xxgk.service.IXxgkUserService;
import com.samr.xxgk.utils.SensitiveCryptoHelper;

/**
 * 信息公开用户 Controller
 *
 * @author samr
 */
@RestController
@RequestMapping("/xxgk/user")
public class XxgkUserController extends BaseController
{
    @Autowired
    private IXxgkUserService xxgkUserService;

    /**
     * 外网用户获取自己的XXGK_USER信息（登录即可访问，无需xxgk:user权限）
     * 返回脱敏字段 + userType（用于前端判断显示哪个表单）
     */
    @GetMapping("/profile")
    public AjaxResult getMyProfile()
    {
        String authUserId = SecurityUtils.getLoginUser().getUser().getAuthUserId();
        XxgkUser xxgkUser = xxgkUserService.selectBySsoUserId(authUserId);
        return AjaxResult.success(xxgkUser);
    }

    /**
     * 查询信息公开用户列表
     */
    @PreAuthorize("@ss.hasPermi('xxgk:user:list')")
    @GetMapping("/list")
    public TableDataInfo list(XxgkUser xxgkUser)
    {
        startPage();
        List<XxgkUser> list = xxgkUserService.selectXxgkUserList(xxgkUser);
        return getDataTable(list);
    }

    /**
     * 获取信息公开用户详细
     */
    @PreAuthorize("@ss.hasPermi('xxgk:user:query')")
    @GetMapping(value = "/{userId}")
    public AjaxResult getInfo(@PathVariable("userId") Long userId)
    {
        XxgkUser user = xxgkUserService.selectXxgkUserById(userId);
        // 内网用户详情：_SM 密文解密回填明文属性，前端展示字段名不变
        SensitiveCryptoHelper.decryptUser(user);
        return AjaxResult.success(user);
    }

    /**
     * 新增信息公开用户
     */
    @PreAuthorize("@ss.hasPermi('xxgk:user:add')")
    @Log(title = "信息公开用户", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody XxgkUser xxgkUser)
    {
        return toAjax(xxgkUserService.insertXxgkUser(xxgkUser));
    }

    /**
     * 修改信息公开用户
     */
    @PreAuthorize("@ss.hasPermi('xxgk:user:edit')")
    @Log(title = "信息公开用户", businessType = BusinessType.UPDATE)
    @PostMapping("/update")
    public AjaxResult edit(@RequestBody XxgkUser xxgkUser)
    {
        return toAjax(xxgkUserService.updateXxgkUser(xxgkUser));
    }

    /**
     * 删除信息公开用户
     */
    @PreAuthorize("@ss.hasPermi('xxgk:user:remove')")
    @Log(title = "信息公开用户", businessType = BusinessType.DELETE)
    @PostMapping("/{userIds}")
    public AjaxResult remove(@PathVariable Long[] userIds)
    {
        return toAjax(xxgkUserService.deleteXxgkUserByIds(userIds, SecurityUtils.getUsername()));
    }
}
