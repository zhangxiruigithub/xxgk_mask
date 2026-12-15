package com.samr.web.controller.system;

import com.samr.common.config.SamrConfig;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import com.samr.common.annotation.Log;
import com.samr.common.annotation.Anonymous;
import com.samr.common.core.controller.BaseController;
import com.samr.common.core.domain.AjaxResult;
import com.samr.common.core.domain.entity.SysUser;
import com.samr.common.core.domain.model.LoginUser;
import com.samr.common.enums.BusinessType;
import com.samr.common.utils.PasswordStrengthUtil;
import com.samr.common.utils.SecurityUtils;
import com.samr.common.utils.StringUtils;
import com.samr.common.utils.file.FileUploadUtils;
import com.samr.common.utils.file.MimeTypeUtils;
import com.samr.framework.web.service.SysLoginService;
import com.samr.framework.web.service.TokenService;
import com.samr.system.service.ISysConfigService;
import com.samr.system.service.ISysUserService;

/**
 * 个人信息 业务处理
 * 
 * @author samr
 */
@RestController
@RequestMapping("/system/user/profile")
public class SysProfileController extends BaseController
{
    @Autowired
    private ISysUserService userService;

    @Autowired
    private TokenService tokenService;

    // updated by zhangxl on 20261027 forceUpdatePwd 验证码校验依赖（匿名接口防暴破），防护强度与登录页一致
    @Autowired
    private SysLoginService loginService;

    @Autowired
    private ISysConfigService configService;

    /**
     * 个人信息
     */
    @GetMapping
    public AjaxResult profile()
    {
        LoginUser loginUser = getLoginUser();
        SysUser user = loginUser.getUser();
        AjaxResult ajax = AjaxResult.success(user);
        ajax.put("roleGroup", userService.selectUserRoleGroup(loginUser.getUsername()));
        ajax.put("postGroup", userService.selectUserPostGroup(loginUser.getUsername()));
        return ajax;
    }

    /**
     * 修改用户
     */
    @Log(title = "个人信息", businessType = BusinessType.UPDATE)
    // updated by zhangxl on 20261027 三方安全测试：PUT 改 POST，根路径加 /edit 统一规范
    @PostMapping("/edit")
    public AjaxResult updateProfile(@RequestBody SysUser user)
    {
        LoginUser loginUser = getLoginUser();
        SysUser sysUser = loginUser.getUser();
        user.setUserName(sysUser.getUserName());
        if (StringUtils.isNotEmpty(user.getPhonenumber()) && !userService.checkPhoneUnique(user))
        {
            return error("修改用户'" + user.getUserName() + "'失败，手机号码已存在");
        }
        if (StringUtils.isNotEmpty(user.getEmail()) && !userService.checkEmailUnique(user))
        {
            return error("修改用户'" + user.getUserName() + "'失败，邮箱账号已存在");
        }
        user.setUserId(sysUser.getUserId());
        user.setPassword(null);
        user.setAvatar(null);
        user.setDeptId(null);
        if (userService.updateUserProfile(user) > 0)
        {
            // 更新缓存用户信息
            sysUser.setNickName(user.getNickName());
            sysUser.setPhonenumber(user.getPhonenumber());
            sysUser.setEmail(user.getEmail());
            sysUser.setSex(user.getSex());
            tokenService.setLoginUser(loginUser);
            return success();
        }
        return error("修改个人信息异常，请联系管理员");
    }

    /**
     * 重置密码
     */
    @Log(title = "个人信息", businessType = BusinessType.UPDATE)
    // updated by zhangxl on 20261027 三方安全测试：PUT 改 POST，params 参数改为 RequestBody Map
    @PostMapping("/updatePwd")
    public AjaxResult updatePwd(@RequestBody Map<String, String> params)
    {
        String oldPassword = params.get("oldPassword");
        String newPassword = params.get("newPassword");
        LoginUser loginUser = getLoginUser();
        String userName = loginUser.getUsername();
        String password = loginUser.getPassword();
        if (!SecurityUtils.matchesPassword(oldPassword, password))
        {
            return error("修改密码失败，旧密码错误");
        }
        if (SecurityUtils.matchesPassword(newPassword, password))
        {
            return error("新密码不能与旧密码相同");
        }
        // updated by zhangxl on 20261027 三方安全测试要求用户自助改密时校验密码复杂度
        String pwdErr = PasswordStrengthUtil.validate(newPassword, userName);
        if (StringUtils.isNotEmpty(pwdErr))
        {
            return error(pwdErr);
        }
        if (userService.resetUserPwd(userName, SecurityUtils.encryptPassword(newPassword)) > 0)
        {
            // 更新缓存用户密码
            loginUser.getUser().setPassword(SecurityUtils.encryptPassword(newPassword));
            tokenService.setLoginUser(loginUser);
            return success();
        }
        return error("修改密码异常，请联系管理员");
    }

    /**
     * 强制改密（免登录，仅三方安全测试 90 天过期场景用）
     * 用户密码过期后登录会被 SysLoginService 拦，提示 4011，前端弹对话框调用此接口完成改密
     * 不鉴权：加 @Anonymous 注解，Spring Security 自动放行
     */
    // updated by zhangxl on 20261027 三方安全测试 90 天强制改密配套接口，免登录，密码过期用户通过登录页弹窗调用
    @Anonymous
    @Log(title = "强制修改密码", businessType = BusinessType.UPDATE)
    @PostMapping("/forceUpdatePwd")
    public AjaxResult forceUpdatePwd(@RequestBody java.util.Map<String, String> params)
    {
        String userName = params.get("username");
        String oldPassword = params.get("oldPassword");
        String newPassword = params.get("newPassword");
        String confirmPassword = params.get("confirmPassword");

        if (StringUtils.isEmpty(userName) || StringUtils.isEmpty(oldPassword)
                || StringUtils.isEmpty(newPassword) || StringUtils.isEmpty(confirmPassword))
        {
            return error("参数不完整");
        }
        if (!newPassword.equals(confirmPassword))
        {
            return error("两次输入的新密码不一致");
        }
        if (newPassword.equals(oldPassword))
        {
            return error("新密码不能与旧密码相同");
        }
        // updated by zhangxl on 20261027 匿名接口防暴破：验证码校验置于旧密码校验之前，验证码错的人探不到旧密码对错
        if (configService.selectCaptchaEnabled())
        {
            loginService.validateCaptcha(userName, params.get("code"), params.get("uuid"));
        }
        // 根据用户名查用户（不走 SecurityUtils，因为用户还没登录）
        SysUser sysUser = userService.selectUserByUserName(userName);
        // updated by zhangxl on 20261027 补停用账号拦截：停用账号不允许经匿名接口改密，防"停用期改密→账号恢复后带新密码复活"
        if (sysUser == null || "1".equals(sysUser.getStatus()) || sysUser.getDelFlag().equals("2"))
        {
            return error("用户不存在或已停用");
        }
        // 校验旧密码正确
        if (!SecurityUtils.matchesPassword(oldPassword, sysUser.getPassword()))
        {
            return error("旧密码错误");
        }
        // 校验新密码复杂度
        String pwdErr = PasswordStrengthUtil.validate(newPassword, userName);
        if (StringUtils.isNotEmpty(pwdErr))
        {
            return error(pwdErr);
        }
        // resetUserPwd SQL 已带 pwd_update_time = sysdate()，90 天计时自动重置
        if (userService.resetUserPwd(userName, SecurityUtils.encryptPassword(newPassword)) > 0)
        {
            return success();
        }
        return error("修改密码异常，请联系管理员");
    }
    @Log(title = "用户头像", businessType = BusinessType.UPDATE)
    @PostMapping("/avatar")
    public AjaxResult avatar(@RequestParam("avatarfile") MultipartFile file) throws Exception
    {
        if (!file.isEmpty())
        {
            LoginUser loginUser = getLoginUser();
            String avatar = FileUploadUtils.upload(SamrConfig.getAvatarPath(), file, MimeTypeUtils.IMAGE_EXTENSION);
            if (userService.updateUserAvatar(loginUser.getUsername(), avatar))
            {
                AjaxResult ajax = AjaxResult.success();
                ajax.put("imgUrl", avatar);
                // 更新缓存用户头像
                loginUser.getUser().setAvatar(avatar);
                tokenService.setLoginUser(loginUser);
                return ajax;
            }
        }
        return error("上传图片异常，请联系管理员");
    }
}
