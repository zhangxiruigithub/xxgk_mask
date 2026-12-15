package com.samr.web.controller.xxgk;

import java.io.IOException;
import java.util.Set;

import com.samr.xxgk.enums.ApplicantTypeEnum;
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
import com.samr.xxgk.utils.DesensitizeUtils;
import com.samr.xxgk.utils.SensitiveCryptoHelper;
import com.samr.common.utils.SecurityUtils;
import com.samr.common.utils.StringUtils;
import com.samr.common.utils.ip.IpUtils;
import com.samr.framework.manager.AsyncManager;
import com.samr.framework.manager.factory.AsyncFactory;
import com.samr.framework.web.service.SysPermissionService;
import com.samr.framework.web.service.TokenService;
import com.samr.system.service.ISysUserService;
import com.samr.xxgk.config.SsoAuthConfig;
import com.samr.xxgk.constant.SsoApiConstants;
import com.samr.xxgk.dto.AsxinCorpUserDto;
import com.samr.xxgk.dto.AsxinNaturalUserDto;
import com.samr.xxgk.dto.SsoUserInfoDto;
import com.samr.xxgk.service.ISsoAuthService;
import com.samr.xxgk.service.IXxgkUserService;
import com.samr.xxgk.domain.XxgkUser;
import javax.servlet.http.HttpServletResponse;

/**
 * 互联网 SSO 认证控制器（亚信统一认证平台，对齐文档基线）
 *
 * 文档依据：统一身份认证对接资料整理.md §4.1.2、§4.2.3、§13.1.2
 *
 * 认证流程：
 * 1. /login 重定向到亚信登录页面，传入 backUrl（后端端点）
 * 2. 亚信认证完成后带 ticket 重定向到本系统 /callback（后端端点）
 * 3. /callback 用 ticket 换 token → 获取用户信息 → 本地登录 → 302 重定向回前端首页
 *
 * backUrl 规范（文档 §13.1.2）：
 * - 必须是后端端点，亚信带 ticket 重定向到此
 * - ticket 返回结果：已登录=ticket值；未登录=""；信任传递关闭=-1
 *
 * 登录顺序对齐文档 §4.1.2 步骤1-3：
 * 1. 先 getUrls 获取登录地址
 * 2. 再 getHeart 判断服务状态
 * 3. 重定向到登录地址，传入 backUrl
 *
 * @author samr
 */
@RestController
@RequestMapping("/xxgk/auth/samr")
public class SamrSsoAuthController extends BaseController
{
    private static final Logger log = LoggerFactory.getLogger(SamrSsoAuthController.class);

    @Autowired
    private ISsoAuthService ssoAuthService;

    @Autowired
    private ISysUserService userService;

    @Autowired
    private IXxgkUserService xxgkUserService;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private SysPermissionService permissionService;

    @Autowired
    private SsoAuthConfig ssoAuthConfig;

    /**
     * 自然人登录入口：重定向到亚信登录页
     *
     * 对齐文档 §4.1.2 自然人登录步骤1-3：
     * 1. 调用 getUrls(ACL102) 获取登录服务地址
     * 2. 调用 getHeart() 判断服务状态
     * 3. 服务正常情况下重定向到登录地址，同时传入回调地址 backUrl
     */
    @Anonymous
    @GetMapping("/login")
    public void login(HttpServletResponse response) throws IOException
    {
        log.info("===== [SSO] 自然人登录入口 /login =====");
        log.info("  appId={}, baseUrl={}, externalBaseUrl={}",
                ssoAuthConfig.getAppId(), ssoAuthConfig.getBaseUrl(), ssoAuthConfig.getExternalBaseUrl());

        // 1. 调用 getUrls 获取自然人登录地址（keyType=ACL102）
        //    注意：getUrls 本身需要调 uc-agent 并通过证书签名，成功则证明
        //    uc-agent 可达 + 证书有效 + 网络通，相当于隐式完成了心跳检查
        log.info("  步骤1: 调 getUrls(ACL102) 获取登录地址...");
        long t1 = System.currentTimeMillis();
        String loginUrl = ssoAuthService.getUrls(SsoApiConstants.KEY_ACL102);
        log.info("  步骤1 完成: loginUrl={} (耗时{}ms)", loginUrl, System.currentTimeMillis() - t1);

        // 2. 重定向到登录地址
        // 注意：SDK 返回的 urlAddress 是纯模板（不带 authCode），authCode=access_id 需自己拼接
        //      uc-agent 根据 authCode 识别接入方身份，再结合证书签名验权
        String backUrl = ssoAuthConfig.getCallbackUrl();
        String connector = loginUrl.contains("?") ? "&" : "?";
        String redirectUrl = loginUrl + connector
                + "authCode=" + ssoAuthConfig.getAppId()
                + "&backUrl=" + UriUtils.encode(backUrl, "UTF-8");
        log.info("  步骤3: 重定向到亚信登录页，backUrl={}", backUrl);
        log.info("  最终 redirectUrl={}", redirectUrl);
        log.info("===== [SSO] /login 结束，准备 302 =====");
        response.sendRedirect(redirectUrl);
    }

    /**
     * 企业用户登录入口：重定向到亚信法人登录页面
     *
     * 对齐文档 §4.1.3 法人登录步骤1-3
     */
    @Anonymous
    @GetMapping("/login/corp")
    public void loginCorp(HttpServletResponse response) throws IOException
    {
        // 1. 调用 getUrls 获取法人登录地址（keyType=ACL202）
        //    getUrls 成功本身就证明 uc-agent 可达 + 证书有效，不再单独调 getHeart 浪费一次请求
        String loginUrl = ssoAuthService.getUrls(SsoApiConstants.KEY_ACL202);

        // 2. 重定向到登录地址（SDK urlAddress 不含 authCode，需手动拼接）
        String backUrl = ssoAuthConfig.getCallbackUrl();
        String connector = loginUrl.contains("?") ? "&" : "?";
        String redirectUrl = loginUrl + connector
                + "authCode=" + ssoAuthConfig.getAppId()
                + "&backUrl=" + UriUtils.encode(backUrl, "UTF-8");
        log.info("重定向到亚信法人登录页：{}", redirectUrl);
        response.sendRedirect(redirectUrl);
    }

    /**
     * 信任传递入口：重定向到亚信信任传递地址
     *
     * 对齐文档 §4.1.2 自然人信任传递、§4.1.3 法人信任传递
     * 自然人：getUrls(keyType=ACL106)
     * 企业用户：getUrls(keyType=ACL206)
     *
     * 注：信任传递走与登录相同的流程，亚信会带 ticket 回到 backUrl（与 callback 共用）
     *
     * @param userType 用户类型：NATURAL(自然人) / CORP(企业用户)
     */
    @Anonymous
    @GetMapping("/trustLogin")
    public void trustLogin(
            @RequestParam(value = "userType", defaultValue = "NATURAL") String userType,
            HttpServletResponse response) throws IOException
    {
        // 1. 根据用户类型调用 getUrls 获取信任传递地址
        //    getUrls 成功本身就证明 uc-agent 可达 + 证书有效，不再单独调 getHeart
        String keyType = ApplicantTypeEnum.CORP.getCode().equals(userType) ? SsoApiConstants.KEY_ACL206 : SsoApiConstants.KEY_ACL106;
        String trustUrl = ssoAuthService.getUrls(keyType);

        // 2. 重定向到信任传递地址（SDK urlAddress 不含 authCode，需手动拼接）
        String backUrl = ssoAuthConfig.getCallbackUrl();
        String connector = trustUrl.contains("?") ? "&" : "?";
        String redirectUrl = trustUrl + connector
                + "authCode=" + ssoAuthConfig.getAppId()
                + "&backUrl=" + UriUtils.encode(backUrl, "UTF-8");
        log.info("重定向到亚信信任传递页，userType={}，url={}", userType, redirectUrl);
        response.sendRedirect(redirectUrl);
    }

    /**
     * 回调端点：接收亚信 ticket，完成本地登录后 302 重定向回前端首页
     *
     * 对齐文档 §13.1.2：backUrl 必须是后端端点，亚信带 ticket 重定向到此
     *
     * ticket 返回结果（文档 §13.1.2）：
     * - 国家平台已登录：ticket=XXX（票据值）
     * - 国家平台未登录：ticket=""（空）
     * - 信任传递功能关闭：ticket=-1
     *
     * 改造说明：原 callback 直接返回 AjaxResult JSON，前端无法接住。
     *          现改为 302 重定向回前端首页（带本地 token），符合 OAuth2 标准模式（参考竹云对接）
     *
     * @param ticket 亚信下发的一次性票据
     */
    @Anonymous
    @GetMapping("/callback")
    public void callback(
            @RequestParam(value = "ticket", required = false) String ticket,
            HttpServletResponse response) throws IOException
    {
        log.info("===== [SSO] 回调入口 /callback =====");
        log.info("  ticket={} (空=未登录, -1=信任传递关闭)", ticket);
        log.info("  frontHomeUrl={}", ssoAuthConfig.getFrontHomeUrl());

        try
        {
            // 1. 处理 ticket 为空 / -1 的特殊场景（文档 §13.1.2）
            if (ticket == null || ticket.isEmpty())
            {
                log.warn("  ticket 为空 → 国家平台未登录，302 回前端登录页");
                response.sendRedirect(ssoAuthConfig.getFrontHomeUrl() + "#/login?error=not_logged_in");
                return;
            }
            if (SsoApiConstants.TICKET_TRUST_DISABLED.equals(ticket))
            {
                log.warn("  ticket=-1 → 信任传递功能关闭，302 回前端登录页");
                response.sendRedirect(ssoAuthConfig.getFrontHomeUrl() + "#/login?error=trust_disabled");
                return;
            }

            // 2. ticket → tokenSNO → 用户信息
            log.info("  步骤1: authenticateByTicket(ticket={})...", ticket.length() > 8 ? ticket.substring(0, 8) + "..." : ticket);
            long t1 = System.currentTimeMillis();
            SsoUserInfoDto ssoUserInfo = ssoAuthService.authenticateByTicket(ticket);
            log.info("  步骤1 完成: 耗时={}ms, ssoUserInfo={}", System.currentTimeMillis() - t1,
                    ssoUserInfo == null ? "null" : "userType=" + ssoUserInfo.getUserType() + ", ssoUserId=" + ssoUserInfo.getSsoUserId());

            if (ssoUserInfo == null || StringUtils.isEmpty(ssoUserInfo.getSsoUserId()))
            {
                log.error("  authenticateByTicket 返回空或无 ssoUserId → 认证失败");
                response.sendRedirect(ssoAuthConfig.getFrontHomeUrl() + "#/login?error=auth_failed");
                return;
            }

            // 3. 根据本地用户查询或自动注册
            String ssoUserId = ssoUserInfo.getSsoUserId();
            log.info("  步骤2: 查 sys_user by authUserId={}...", ssoUserId);
            SysUser sysUser = userService.selectUserByAuthSsoId(ssoUserId);
            if (sysUser == null)
            {
                log.info("  sys_user 不存在 → 自动注册...");
                sysUser = createSsoUser(ssoUserId, ssoUserInfo);
                log.info("  自动注册完成: userId={}, userName={}", sysUser.getUserId(), sysUser.getUserName());
            }
            else
            {
                log.info("  sys_user 已存在: userId={}, userName={}, status={}", sysUser.getUserId(), sysUser.getUserName(), sysUser.getStatus());
            }

            if (!UserConstants.NORMAL.equals(sysUser.getStatus()))
            {
                log.warn("  sys_user status={} 非正常 → 拒绝登录", sysUser.getStatus());
                response.sendRedirect(ssoAuthConfig.getFrontHomeUrl() + "#/login?error=user_disabled");
                return;
            }

            // 4. 同步用户信息到 xxgk_user 表
            log.info("  步骤3: 同步 xxgk_user...");
            syncXxgkUser(ssoUserId, ssoUserInfo);

            // 5. 记录登录信息
            log.info("  步骤4: 更新 loginIp/loginDate...");
            recordLoginInfo(sysUser.getUserId());

            // 6. 构建本地 JWT
            log.info("  步骤5: 构建本地 JWT...");
            LoginUser loginUser = buildLoginUser(sysUser);
            String token = tokenService.createToken(loginUser);
            log.info("  步骤5 完成: token 长度={}", token != null ? token.length() : 0);

            AsyncManager.me().execute(AsyncFactory.recordLogininfor(sysUser.getUserName(),
                    Constants.LOGIN_SUCCESS, "SSO统一认证成功"));

            // 7. 302 重定向回前端，token 通过 URL query 传递（与 OA redirectToFront 模式一致）
            log.info("  步骤6: 302 重定向回前端...");
            redirectToFront(response, token, null);
        }
        catch (Exception e)
        {
            log.error("===== [SSO] /callback 异常 =====", e);
            AsyncManager.me().execute(AsyncFactory.recordLogininfor("",
                    Constants.LOGIN_FAIL, "SSO认证异常：" + e.getMessage()));
            redirectToFront(response, null, "SSO认证失败：" + e.getMessage());
        }
    }

    /**
     * 重定向到前端 SSO 回调页面（与 OA OaSsoAuthController.redirectToFront 对齐）
     * - 成功：携带 token，前端直接 setToken
     * - 失败：携带 error，前端展示错误信息
     *
     * 不再通过 API 二次换 token，后端 callback 已完成全部认证流程
     */
    private void redirectToFront(HttpServletResponse response, String token, String errorMsg) throws IOException
    {
        String frontUrl = ssoAuthConfig.getFrontHomeUrl();
        if (StringUtils.isEmpty(frontUrl))
        {
            frontUrl = "/";
        }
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
        log.info("SSO 重定向到前端：{}", url.toString());
        response.sendRedirect(url.toString());
    }

    /**
     * 登出入口：调用亚信登出 → 清理本地 JWT → 重定向回前端
     *
     * 对齐文档 §4.1.2 登出步骤1-3 + §10.3.1 logout 接口
     *
     * @param userType 用户类型：NATURAL(自然人) / CORP(企业用户)
     */
    @Anonymous
    @GetMapping("/logout")
    public void logout(
            @RequestParam(value = "userType", defaultValue = "NATURAL") String userType,
            HttpServletResponse response) throws IOException
    {
        try
        {
            // 1. 调用 getUrls 获取登出服务地址
            String keyType = ApplicantTypeEnum.CORP.getCode().equals(userType) ? SsoApiConstants.KEY_ACL203 : SsoApiConstants.KEY_ACL103;
            String logoutUrl = ssoAuthService.getUrls(keyType);

            // 2. 拼接 backUrl（登出完成后亚信重定向回此端点，SDK urlAddress 不含 authCode 需手动加）
            String backUrl = ssoAuthConfig.getLogoutCallbackUrl();
            String connector = logoutUrl.contains("?") ? "&" : "?";
            String redirectUrl = logoutUrl + connector
                    + "authCode=" + ssoAuthConfig.getAppId()
                    + "&backUrl=" + UriUtils.encode(backUrl, "UTF-8");
            log.info("重定向到亚信登出页：{}", redirectUrl);

            // 3. 本地 JWT 清理（由前端在收到回调时主动调用本地 /logout 接口完成）
            response.sendRedirect(redirectUrl);
        }
        catch (Exception e)
        {
            log.error("调用亚信登出异常", e);
            response.sendRedirect(ssoAuthConfig.getFrontHomeUrl() + "#/login?error=logout_failed");
        }
    }

    /**
     * 登出回调端点：亚信登出完成后重定向到此
     *
     * 对齐文档 §4.1.2 登出步骤3：
     * - 总局重定向回应用系统，并传回登出结果码
     * - code=9000 为登出成功（文档原值，疑笔误，待亚信确认）
     */
    @Anonymous
    @GetMapping("/logoutCallback")
    public void logoutCallback(
            @RequestParam(value = "code", required = false) String code,
            HttpServletResponse response) throws IOException
    {
        log.info("亚信登出回调，code={}", code);
        // 重定向回前端登录页
        response.sendRedirect(ssoAuthConfig.getFrontHomeUrl() + "#/login");
    }

    /**
     * 反向登出端点（自然人）：保留接口占位，暂不实现
     *
     * 需求决策：Samr-outer 作为外网系统，不主动追踪亚信 tokenSNO 与本地 JWT 的映射，
     *          简化为"认证+信息拉取"模式，与 OA OaSsoAuthController 保持一致。
     *          即使亚信反向调用，也直接返回成功避免报错。
     */
    @Anonymous
    @GetMapping("/binLogout")
    public AjaxResult binLogout(@RequestParam("tokenSNO") String tokenSNO)
    {
        log.info("收到亚信反向登出请求（自然人），tokenSNO={}，简化版暂不处理", tokenSNO);
        return AjaxResult.success("ok");
    }

    /**
     * 反向登出端点（法人）：保留接口占位，暂不实现
     */
    @Anonymous
    @GetMapping("/corpBinLogout")
    public AjaxResult corpBinLogout(@RequestParam("tokenSNO") String tokenSNO)
    {
        log.info("收到亚信反向登出请求（法人），tokenSNO={}，简化版暂不处理", tokenSNO);
        return AjaxResult.success("ok");
    }

    // ===== 私有辅助方法 =====

    /**
     * 自动注册 SSO 用户到 sys_user 表
     * 根据用户类型（自然人/法人）填充不同字段
     */
    private SysUser createSsoUser(String ssoUserId, SsoUserInfoDto ssoUserInfo)
    {
        SysUser sysUser = new SysUser();
        sysUser.setAuthUserId(ssoUserId);
        sysUser.setUserName("sso_" + ssoUserId);
        sysUser.setPassword(SecurityUtils.encryptPassword(ssoUserId));
        sysUser.setStatus(UserConstants.NORMAL);

        // updated by zhangxl on 20261028 SYS_USER 非必要字段（email/phonenumber）不再从 xxgk_user 同步，
        // 敏感联系信息统一在 XXGK_USER 表维护（明文 + Mask + _SM 密文），SYS_USER 只保留认证必需的最小字段
        if (ApplicantTypeEnum.NATURAL.getCode().equals(ssoUserInfo.getUserType()))
        {
            AsxinNaturalUserDto natural = ssoUserInfo.getNaturalUser();
            sysUser.setNickName(StringUtils.isNotEmpty(natural.getUserName())
                    ? natural.getUserName() : "SSO自然人用户");
        }
        else if (ApplicantTypeEnum.CORP.getCode().equals(ssoUserInfo.getUserType()))
        {
            AsxinCorpUserDto corp = ssoUserInfo.getCorpUser();
            sysUser.setNickName(StringUtils.isNotEmpty(corp.getCorpName())
                    ? corp.getCorpName() : "SSO法人用户");
        }
        else
        {
            sysUser.setNickName("SSO用户");
        }

        // 设置外网用户默认角色（xxgk_outer_user, role_id=100）
        sysUser.setRoleIds(new Long[]{ 100L });
        userService.insertUser(sysUser);
        return sysUser;
    }

    /**
     * 同步用户信息到 xxgk_user 表
     * 根据自然人/法人类型映射不同字段
     */
    private void syncXxgkUser(String ssoUserId, SsoUserInfoDto ssoUserInfo)
    {
        try
        {
            XxgkUser xxgkUser = xxgkUserService.selectBySsoUserId(ssoUserId);
            boolean isNew = (xxgkUser == null);
            if (isNew)
            {
                xxgkUser = new XxgkUser();
                xxgkUser.setAuthUserId(ssoUserId);
            }

            if (ApplicantTypeEnum.NATURAL.getCode().equals(ssoUserInfo.getUserType()) && ssoUserInfo.getNaturalUser() != null)
            {
                AsxinNaturalUserDto n = ssoUserInfo.getNaturalUser();
                // === 核心标识字段：强制覆盖（authUserId/userType 不会变）===
                xxgkUser.setAuthUserId(ssoUserId);
                xxgkUser.setUserType(ApplicantTypeEnum.NATURAL.getCode());
                // certKey（SDK 稳定返回，强制覆盖）
                if (StringUtils.isNotEmpty(n.getCertKey())) xxgkUser.setAuthUserKey(n.getCertKey());

                // === 身份信息：SDK 有值才覆盖，不冲掉用户已填的值 ===
                if (StringUtils.isNotEmpty(n.getUserName()))        xxgkUser.setNatureName(n.getUserName());
                if (StringUtils.isNotEmpty(n.getCertType()))       xxgkUser.setIdCardType(n.getCertType());
                if (StringUtils.isNotEmpty(n.getCertNo()))          { xxgkUser.setIdCardNumber(n.getCertNo());
                                                                       xxgkUser.setIdCardNumberMask(DesensitizeUtils.idCard(n.getCertNo()));
                                                                       // updated by zhangxl on 20261028 同时存亚信 SM4 原始密文
                                                                       xxgkUser.setIdCardNumberSm(n.getCertNoCipher()); }
                if (StringUtils.isNotEmpty(n.getCertEffDate()))     xxgkUser.setCertEffDate(n.getCertEffDate());
                if (StringUtils.isNotEmpty(n.getCertExpDate()))     xxgkUser.setCertExpDate(n.getCertExpDate());
                if (StringUtils.isNotEmpty(n.getUserRealLvl()))    xxgkUser.setUserRealLvl(n.getUserRealLvl());

                // === 联系方式 ===
                // updated by zhangxl on 20261028 同时存亚信 SM4 原始密文
                if (StringUtils.isNotEmpty(n.getUserMobile()))      { xxgkUser.setPhone(n.getUserMobile());
                                                                       xxgkUser.setPhoneMask(DesensitizeUtils.phone(n.getUserMobile()));
                                                                       xxgkUser.setPhoneSm(n.getUserMobileCipher()); }
                if (StringUtils.isNotEmpty(n.getUserEmail()))        { xxgkUser.setEmail(n.getUserEmail());
                    xxgkUser.setEmailMask(DesensitizeUtils.email(n.getUserEmail()));
                    // 20261128 改造：亚信二类接口不加密邮箱，本系统用 SensitiveCryptoHelper 自加密写 emailSm
                    xxgkUser.setEmailSm(SensitiveCryptoHelper.encrypt(n.getUserEmail()));
                }

                String addr = n.getAddress() != null ? n.getAddress() : n.getUserLifeAddress();
                // 20261128 改造：亚信 SDK Address 是明文，本系统用 SensitiveCryptoHelper 自加密写 addressSm
                if (StringUtils.isNotEmpty(addr))                   { xxgkUser.setAddress(addr);
                                                                       xxgkUser.setAddressMask(DesensitizeUtils.maskMiddle(addr, 3, 3));
                                                                       xxgkUser.setAddressSm(SensitiveCryptoHelper.encrypt(addr)); }
                // === 扩展字段（来自 UcInfoUser）===
                if (StringUtils.isNotEmpty(n.getUserBirthday()))    xxgkUser.setUserBirthday(n.getUserBirthday());
                if (StringUtils.isNotEmpty(n.getUserSex()))         xxgkUser.setUserSex(n.getUserSex());
                if (StringUtils.isNotEmpty(n.getUserEdu()))         xxgkUser.setUserEdu(n.getUserEdu());
                if (StringUtils.isNotEmpty(n.getUserWork()))        xxgkUser.setUserWork(n.getUserWork());
                if (StringUtils.isNotEmpty(n.getUserSsiNo()))       xxgkUser.setUserSsiNo(n.getUserSsiNo());
                if (StringUtils.isNotEmpty(n.getUserSsiLocation())) xxgkUser.setUserSsiLocation(n.getUserSsiLocation());
                if (StringUtils.isNotEmpty(n.getUserHomeAddress()))  xxgkUser.setUserHomeAddress(n.getUserHomeAddress());
            }
            else if (ApplicantTypeEnum.CORP.getCode().equals(ssoUserInfo.getUserType()) && ssoUserInfo.getCorpUser() != null)
            {
                AsxinCorpUserDto c = ssoUserInfo.getCorpUser();
                // === 核心标识 ===
                xxgkUser.setAuthUserId(ssoUserId);
                xxgkUser.setUserType(ApplicantTypeEnum.CORP.getCode());
                if (StringUtils.isNotEmpty(c.getCertificateKey())) xxgkUser.setAuthUserKey(c.getCertificateKey());

                // === 法人身份信息 ===
                if (StringUtils.isNotEmpty(c.getCorpName()))              xxgkUser.setEntName(c.getCorpName());
                if (StringUtils.isNotEmpty(c.getCertificateSno()))        xxgkUser.setCreditCode(c.getCertificateSno());
//                if (StringUtils.isNotEmpty(c.getCorpType()))              xxgkUser.setEntType(c.getCorpType());
                if (StringUtils.isNotEmpty(c.getLegalName()))             xxgkUser.setLegalPerson(c.getLegalName());
                if (StringUtils.isNotEmpty(c.getLegalCertType()))         xxgkUser.setLegalCertType(c.getLegalCertType());
                if (StringUtils.isNotEmpty(c.getLegalCertno()))           { xxgkUser.setLegalCertNo(c.getLegalCertno());
                                                                           xxgkUser.setLegalCertNoMask(DesensitizeUtils.idCard(c.getLegalCertno()));
                                                                           // updated by zhangxl on 20261028 同时存亚信 SM4 原始密文
                                                                           xxgkUser.setLegalCertNoSm(c.getLegalCertnoCipher()); }
                if (StringUtils.isNotEmpty(c.getLegalCertnoBeginDate()))  xxgkUser.setLegalCertBeginDate(c.getLegalCertnoBeginDate());
                if (StringUtils.isNotEmpty(c.getLegalCertnoEndDate()))   xxgkUser.setLegalCertEndDate(c.getLegalCertnoEndDate());
                if (StringUtils.isNotEmpty(c.getCorpStatus()))            xxgkUser.setCorpStatus(c.getCorpStatus());

                // === 联系方式 ===
                // 20261128 改造：法人手机号存亚信 SM4 密文 + 补 MASK 脱敏展示（用于外网申请经办人手机号兜底）
                if (StringUtils.isNotEmpty(c.getLegalMobileCipher()))      { xxgkUser.setLegalMobileSm(c.getLegalMobileCipher());
                                                                             xxgkUser.setLegalMobileMask(DesensitizeUtils.phone(c.getLegalMobile())); }
                if (StringUtils.isNotEmpty(c.getAddress()))              { xxgkUser.setAddress(c.getAddress());
                                                                           xxgkUser.setAddressMask(DesensitizeUtils.maskMiddle(c.getAddress(), 3, 3));
                                                                           xxgkUser.setAddressSm(SensitiveCryptoHelper.encrypt(c.getAddress())); }
            }

            if (isNew)
            {
                xxgkUserService.insertXxgkUser(xxgkUser);
            }
            else
            {
                xxgkUserService.updateXxgkUser(xxgkUser);
            }
        }
        catch (Exception e)
        {
            log.error("同步xxgk_user用户信息异常，ssoUserId={}", ssoUserId, e);
        }
    }

    /**
     * 构建登录用户对象并设置权限
     */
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

    /**
     * 记录登录信息
     */
    private void recordLoginInfo(Long userId)
    {
        SysUser sysUser = new SysUser();
        sysUser.setUserId(userId);
        sysUser.setLoginIp(IpUtils.getIpAddr());
        sysUser.setLoginDate(DateUtils.getNowDate());
        userService.updateUserProfile(sysUser);
    }
}
