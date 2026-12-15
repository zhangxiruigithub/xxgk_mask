package com.samr.framework.web.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import javax.annotation.Resource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import com.samr.common.constant.CacheConstants;
import com.samr.common.constant.Constants;
import com.samr.common.constant.UserConstants;
import com.samr.common.core.domain.entity.SysUser;
import com.samr.common.core.domain.model.LoginUser;
import com.samr.common.core.redis.RedisCache;
import com.samr.common.exception.ServiceException;
import com.samr.common.exception.user.BlackListException;
import com.samr.common.exception.user.CaptchaException;
import com.samr.common.exception.user.CaptchaExpireException;
import com.samr.common.exception.user.UserNotExistsException;
import com.samr.common.exception.user.UserPasswordNotMatchException;
import com.samr.common.utils.DateUtils;
import com.samr.common.utils.MessageUtils;
import com.samr.common.utils.StringUtils;
import com.samr.common.utils.ip.IpUtils;
import com.samr.framework.manager.AsyncManager;
import com.samr.framework.manager.factory.AsyncFactory;
import com.samr.framework.security.context.AuthenticationContextHolder;
import com.samr.system.service.ISysConfigService;
import com.samr.system.service.ISysUserService;

/**
 * 登录校验方法
 * 
 * @author samr
 */
@Component
public class SysLoginService
{
    // updated by zhangxl on 20261029 密码强制修改周期可配置，默认 90 天；值 ≤ 0 表示关闭强制改密
    @Value("${user.password.passwordExpireDays:90}")
    private int passwordExpireDays;

    @Autowired
    private TokenService tokenService;

    @Resource
    private AuthenticationManager authenticationManager;

    @Autowired
    private RedisCache redisCache;
    
    @Autowired
    private ISysUserService userService;

    @Autowired
    private ISysConfigService configService;

    /**
     * 登录验证
     * 
     * @param username 用户名
     * @param password 密码
     * @param code 验证码
     * @param uuid 唯一标识
     * @return 结果
     */
    public String login(String username, String password, String code, String uuid)
    {
        // 验证码校验
        validateCaptcha(username, code, uuid);
        // 登录前置校验
        loginPreCheck(username, password);
        // 用户验证
        Authentication authentication = null;
        try
        {
            UsernamePasswordAuthenticationToken authenticationToken = new UsernamePasswordAuthenticationToken(username, password);
            AuthenticationContextHolder.setContext(authenticationToken);
            // 该方法会去调用UserDetailsServiceImpl.loadUserByUsername
            authentication = authenticationManager.authenticate(authenticationToken);
        }
        catch (Exception e)
        {
            if (e instanceof BadCredentialsException)
            {
                AsyncManager.me().execute(AsyncFactory.recordLogininfor(username, Constants.LOGIN_FAIL, MessageUtils.message("user.password.not.match")));
                throw new UserPasswordNotMatchException();
            }
            else
            {
                AsyncManager.me().execute(AsyncFactory.recordLogininfor(username, Constants.LOGIN_FAIL, e.getMessage()));
                throw new ServiceException(e.getMessage());
            }
        }
        finally
        {
            AuthenticationContextHolder.clearContext();
        }
        AsyncManager.me().execute(AsyncFactory.recordLogininfor(username, Constants.LOGIN_SUCCESS, MessageUtils.message("user.login.success")));
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        recordLoginInfo(loginUser.getUserId());
        // updated by zhangxl on 20261027 三方安全测试要求 90 天强制改密，仅原生密码登录拦截，SSO（OA/亚信）用户密码由外部平台管理不走这里；原先误放在 TokenService.createToken() 导致 SSO 用户也被拦，已修复
        checkPasswordExpired(loginUser.getUser());
        return tokenService.createToken(loginUser);
    }

    /**
     * 校验验证码
     * 
     * @param username 用户名
     * @param code 验证码
     * @param uuid 唯一标识
     * @return 结果
     */
    public void validateCaptcha(String username, String code, String uuid)
    {
        boolean captchaEnabled = configService.selectCaptchaEnabled();
        if (captchaEnabled)
        {
            String verifyKey = CacheConstants.CAPTCHA_CODE_KEY + StringUtils.nvl(uuid, "");
            String captcha = redisCache.getCacheObject(verifyKey);
            redisCache.deleteObject(verifyKey);
            if (captcha == null)
            {
                AsyncManager.me().execute(AsyncFactory.recordLogininfor(username, Constants.LOGIN_FAIL, MessageUtils.message("user.jcaptcha.expire")));
                throw new CaptchaExpireException();
            }
            if (!code.equalsIgnoreCase(captcha))
            {
                AsyncManager.me().execute(AsyncFactory.recordLogininfor(username, Constants.LOGIN_FAIL, MessageUtils.message("user.jcaptcha.error")));
                throw new CaptchaException();
            }
        }
    }

    /**
     * 登录前置校验
     * @param username 用户名
     * @param password 用户密码
     */
    public void loginPreCheck(String username, String password)
    {
        // 用户名或密码为空 错误
        if (StringUtils.isEmpty(username) || StringUtils.isEmpty(password))
        {
            AsyncManager.me().execute(AsyncFactory.recordLogininfor(username, Constants.LOGIN_FAIL, MessageUtils.message("not.null")));
            throw new UserNotExistsException();
        }
        // 密码如果不在指定范围内 错误
        if (password.length() < UserConstants.PASSWORD_MIN_LENGTH
                || password.length() > UserConstants.PASSWORD_MAX_LENGTH)
        {
            AsyncManager.me().execute(AsyncFactory.recordLogininfor(username, Constants.LOGIN_FAIL, MessageUtils.message("user.password.not.match")));
            throw new UserPasswordNotMatchException();
        }
        // 用户名不在指定范围内 错误
        if (username.length() < UserConstants.USERNAME_MIN_LENGTH
                || username.length() > UserConstants.USERNAME_MAX_LENGTH)
        {
            AsyncManager.me().execute(AsyncFactory.recordLogininfor(username, Constants.LOGIN_FAIL, MessageUtils.message("user.password.not.match")));
            throw new UserPasswordNotMatchException();
        }
        // IP黑名单校验
        String blackStr = configService.selectConfigByKey("sys.login.blackIPList");
        if (IpUtils.isMatchedIp(blackStr, IpUtils.getIpAddr()))
        {
            AsyncManager.me().execute(AsyncFactory.recordLogininfor(username, Constants.LOGIN_FAIL, MessageUtils.message("login.blocked")));
            throw new BlackListException();
        }
    }

    /**
     * 记录登录信息
     *
     * @param userId 用户ID
     */
    public void recordLoginInfo(Long userId)
    {
        SysUser sysUser = new SysUser();
        sysUser.setUserId(userId);
        sysUser.setLoginIp(IpUtils.getIpAddr());
        sysUser.setLoginDate(DateUtils.getNowDate());
        userService.updateUserProfile(sysUser);
    }

    /**
     * 检查密码是否已超过有效期（天数可配，application.yml → user.password.passwordExpireDays）
     * 仅原生密码登录入口调用，SSO（OA/亚信）用户不走这里
     * 超时则抛 ServiceException("密码已超过 N 天有效期...", 4011)
     * null 安全：未写 pwd_update_time 的老用户直接放行
     * 配置 ≤ 0 时跳过检查（即关闭强制改密功能）
     * updated by zhangxl on 20261029 改为读取 yml 配置，不再硬编码 90 天
     */
    private void checkPasswordExpired(SysUser sysUser)
    {
        // 配置 ≤ 0 表示关闭强制改密
        if (passwordExpireDays <= 0)
        {
            return;
        }
        if (sysUser == null || sysUser.getPwdUpdateTime() == null)
        {
            return;
        }
        long days = ChronoUnit.DAYS.between(sysUser.getPwdUpdateTime().toInstant(), Instant.now());
        if (days >= passwordExpireDays)
        {
            throw new ServiceException("密码已超过" + passwordExpireDays + "天有效期，请修改密码后登录", 4011);
        }
    }
}
