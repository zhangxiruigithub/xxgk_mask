
package com.samr.web.controller.xxgk;

import java.io.IOException;
import java.util.Set;
import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriUtils;
import com.samr.common.annotation.Anonymous;
import com.samr.common.constant.Constants;
import com.samr.common.constant.UserConstants;
import com.samr.common.core.controller.BaseController;
import com.samr.common.core.domain.AjaxResult;
import com.samr.common.core.domain.entity.SysUser;
import com.samr.common.core.domain.model.LoginUser;
import com.samr.common.utils.DateUtils;
import com.samr.common.utils.SecurityUtils;
import com.samr.common.utils.StringUtils;
import com.samr.common.utils.ip.IpUtils;
import com.samr.framework.manager.AsyncManager;
import com.samr.framework.manager.factory.AsyncFactory;
import com.samr.framework.web.service.SysPermissionService;
import com.samr.framework.web.service.TokenService;
import com.samr.system.service.ISysUserService;
import com.samr.xxgk.config.OaSsoConfig;
import com.samr.xxgk.dto.OaSsoTokenDto;
import com.samr.xxgk.dto.OaUserInfoDto;
import com.samr.xxgk.service.IOaSsoAuthService;

@RestController
@RequestMapping("/xxgk/auth/oa")
public class OaSsoAuthController extends BaseController
{
    private static final Logger log = LoggerFactory.getLogger(OaSsoAuthController.class);

    @Autowired
    private IOaSsoAuthService oaSsoAuthService;

    @Autowired
    private ISysUserService userService;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private SysPermissionService permissionService;

    @Autowired
    private OaSsoConfig oaSsoConfig;

    @Anonymous
    @GetMapping("/login")
    public void login(HttpServletRequest request, HttpServletResponse response) throws IOException
    {
        // 生成随机state用于CSRF校验
        String state = java.util.UUID.randomUUID().toString().replace("-", "");
        HttpSession session = request.getSession();
        session.setAttribute("oauth_state", state);
        
        String loginUrl = oaSsoConfig.getAuthorizeFullUrl(state);
        log.info("重定向到竹云OA登录页：{}", loginUrl);
        response.sendRedirect(loginUrl);
    }

    @Anonymous
    @GetMapping("/callback")
    public void callback(
            @RequestParam("code") String code,
            @RequestParam(value = "state", required = false) String state,
            HttpServletRequest request,
            HttpServletResponse response) throws IOException
    {
        try
        {
            // 1. CSRF校验
            if (StringUtils.isEmpty(state))
            {
                redirectToFront(response, null, "CSRF校验失败：缺少state参数");
                return;
            }

            HttpSession session = request.getSession();
            String expectedState = (String) session.getAttribute("oauth_state");
            if (StringUtils.isEmpty(expectedState) || !expectedState.equals(state))
            {
                redirectToFront(response, null, "CSRF校验失败：state不匹配");
                return;
            }
            // 校验通过后清除session中的state
            session.removeAttribute("oauth_state");

            // 2. 获取Token（code 只能用一次，后续复用这个 token）
            OaSsoTokenDto ssoToken = oaSsoAuthService.getTokenByCode(code);
            if (ssoToken == null || ssoToken.getAccess_token() == null)
            {
                redirectToFront(response, null, "获取Token失败");
                return;
            }

            // 将access_token存入Session（用于后续Cookie设置）
            session.setAttribute("oa_access_token", ssoToken.getAccess_token());

            // 3. 获取用户信息（v0.1 规范需要传 access_token + uid 两个参数）
            // 直接用已拿到的 token + uid，不再重复用 code 换 token
            log.info("准备调用getUserInfo，access_token长度：{}，uid参数：{}",
                    ssoToken.getAccess_token() != null ? ssoToken.getAccess_token().length() : 0,
                    ssoToken.getUid());
            OaUserInfoDto oaUser = oaSsoAuthService.getUserInfo(
                    ssoToken.getAccess_token(), ssoToken.getUid());
            log.info("getUserInfo返回结果：uid={}，loginName={}",
                    oaUser != null ? oaUser.getUid() : "null",
                    oaUser != null ? oaUser.getLoginName() : "null");
            if (oaUser == null || StringUtils.isEmpty(oaUser.getUid()))
            {
                redirectToFront(response, null, "获取竹云OA用户信息失败");
                return;
            }

            String oaUserId = oaUser.getUid();

            SysUser sysUser = userService.selectUserByAuthSsoId(oaUserId);
            if (sysUser == null)
            {
                sysUser = createOaSsoUser(oaUserId, oaUser);
            }

            if (!UserConstants.NORMAL.equals(sysUser.getStatus()))
            {
                redirectToFront(response, null, "用户已被停用，请联系管理员");
                return;
            }

            recordLoginInfo(sysUser.getUserId());

            LoginUser loginUser = buildLoginUser(sysUser);
            String token = tokenService.createToken(loginUser);

            // 4. 设置access_token Cookie（三方安全扫描要求：HttpOnly + Secure + SameSite）
            // 注：Servlet Cookie API 无 SameSite 属性，用 addHeader 手动拼 Set-Cookie
            String accessToken = (String) session.getAttribute("oa_access_token");
            if (StringUtils.isNotEmpty(accessToken))
            {
                response.addHeader("Set-Cookie",
                    "access_token=" + accessToken
                    + "; Path=/"
                    + "; HttpOnly"
                    + "; Secure"
                    + "; SameSite=Strict"
                    + "; Max-Age=43200");
                log.info("设置access_token Cookie成功（HttpOnly + Secure + SameSite=Strict）");
                // 清除Session中的token
                session.removeAttribute("oa_access_token");
            }

            AsyncManager.me().execute(AsyncFactory.recordLogininfor(sysUser.getUserName(),
                    Constants.LOGIN_SUCCESS, "竹云OA统一认证成功"));

            // 5. 重定向到前端SSO回调页面，携带token
            redirectToFront(response, token, null);
        }
        catch (Exception e)
        {
            log.error("竹云OA认证回调异常", e);
            AsyncManager.me().execute(AsyncFactory.recordLogininfor("",
                    Constants.LOGIN_FAIL, "竹云OA认证异常：" + e.getMessage()));
            redirectToFront(response, null, "竹云OA认证失败，请稍后重试");
        }
    }

    /**
     * 重定向到前端SSO回调页面
     * 认证成功携带token，认证失败携带error消息
     *
     * @param response 响应对象
     * @param token 认证成功时携带的token，为空表示认证失败
     * @param errorMsg 认证失败时的错误消息
     */
    private void redirectToFront(HttpServletResponse response, String token, String errorMsg) throws IOException
    {
        String frontUrl = oaSsoConfig.getFrontUrl();
        if (StringUtils.isEmpty(frontUrl))
        {
            frontUrl = "/";
        }
        // 去掉末尾的斜杠，避免重定向地址出现双斜杠
        if (frontUrl.endsWith("/"))
        {
            frontUrl = frontUrl.substring(0, frontUrl.length() - 1);
        }
        StringBuilder url = new StringBuilder(frontUrl);
        url.append("/#/sso/callback");
        if (StringUtils.isNotEmpty(token))
        {
            url.append("?token=").append(token);
        }
        else
        {
            url.append("?error=").append(java.net.URLEncoder.encode(errorMsg, "UTF-8"));
        }
        log.info("SSO重定向到前端：{}", url.toString());
        response.sendRedirect(url.toString());
    }

    /**
     * 注销SSO登录
     * 清理Cookie并注销Token
     */
    @GetMapping("/logout")
    public AjaxResult logout(HttpServletRequest request, HttpServletResponse response)
    {
        try
        {
            // 1. 获取Cookie中的access_token
            String accessToken = getCookieValue(request, "access_token");
            
            // 2. 注销Token
            if (StringUtils.isNotEmpty(accessToken))
            {
                oaSsoAuthService.revokeToken(accessToken);
                log.info("注销Token成功");
            }
            
            // 3. 清理Cookie
            cleanCookies(request, response);
            log.info("清理Cookie成功");
            
            return AjaxResult.success("注销成功");
        }
        catch (Exception e)
        {
            log.error("注销SSO登录异常", e);
            return AjaxResult.error("注销失败：" + e.getMessage());
        }
    }

    /**
     * 创建OA SSO 用户
     * 基于 v0.1 getUserInfo 返回的用户字段自动注册
     */
    private SysUser createOaSsoUser(String oaUserId, OaUserInfoDto oaUser)
    {
        SysUser sysUser = new SysUser();
        sysUser.setAuthUserId(oaUserId);
        // 自动注册用户：userName 用 loginName 加 oa_ 前缀（避免和本地用户重名）
        String loginName = oaUser.getLoginName();
        sysUser.setUserName("oa_" + (loginName != null ? loginName : oaUserId));
        sysUser.setPassword(SecurityUtils.encryptPassword(oaUserId));
        sysUser.setStatus(UserConstants.NORMAL);
        sysUser.setLoginIp(IpUtils.getIpAddr());
        sysUser.setLoginDate(DateUtils.getNowDate());
        // 用户姓名：优先用 displayName，其次 loginName，最后兜底 "OA用户"
        String displayName = oaUser.getDisplayName();
        sysUser.setNickName(StringUtils.isNotEmpty(displayName) ? displayName :
                (StringUtils.isNotEmpty(loginName) ? loginName : "OA用户"));
        sysUser.setEmail(oaUser.getMail());
        sysUser.setPhonenumber(oaUser.getMobile());
        userService.insertUser(sysUser);
        return sysUser;
    }

    private LoginUser buildLoginUser(SysUser sysUser)
    {
        Set<String> permissions = permissionService.getMenuPermission(sysUser);
        LoginUser loginUser = new LoginUser();
        loginUser.setUserId(sysUser.getUserId());
        loginUser.setDeptId(sysUser.getDeptId());
        loginUser.setUser(sysUser);
        loginUser.setPermissions(permissions);
        return loginUser;
    }

    private void recordLoginInfo(Long userId)
    {
        SysUser sysUser = new SysUser();
        sysUser.setUserId(userId);
        sysUser.setLoginIp(IpUtils.getIpAddr());
        sysUser.setLoginDate(DateUtils.getNowDate());
        userService.updateUserProfile(sysUser);
    }

    /**
     * 从Session中获取access_token
     * 注意：实际项目中需要在authenticateByCode后将accessToken存入Session
     */
    private String getAccessTokenFromSession(HttpSession session)
    {
        // 从Session中获取access_token（需要在Service层存储）
        return (String) session.getAttribute("oa_access_token");
    }

    /**
     * 从Cookie中获取指定名称的值
     */
    private String getCookieValue(HttpServletRequest request, String cookieName)
    {
        Cookie[] cookies = request.getCookies();
        if (cookies != null)
        {
            for (Cookie cookie : cookies)
            {
                if (cookie.getName().equals(cookieName))
                {
                    return cookie.getValue();
                }
            }
        }
        return null;
    }

    /**
     * 清理所有Cookie（用 addHeader 确保清理时也带 SameSite/Secure，与写入时属性一致）
     */
    private void cleanCookies(HttpServletRequest request, HttpServletResponse response)
    {
        if (request != null && request.getCookies() != null)
        {
            for (Cookie cookie : request.getCookies())
            {
                response.addHeader("Set-Cookie",
                    cookie.getName() + "="
                    + "; Path=/"
                    + "; HttpOnly"
                    + "; Secure"
                    + "; SameSite=Strict"
                    + "; Max-Age=0");
            }
        }
    }
}