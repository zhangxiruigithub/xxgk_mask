package com.samr.xxgk.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 亚信统一认证平台 SDK 配置（对齐文档基线）
 *
 * 文档依据：统一身份认证对接资料整理.md §7.2、§7.3、§13.1.2
 *
 * 配置项说明：
 * - backUrl 必须是后端端点，亚信带 ticket 重定向到此（文档 §13.1.2）
 * - 接口分级按接口类型分别配置（文档 §7.2），不再一刀切
 * - 时间戳 time_stamp 必传（文档 §7.3）
 *
 * @author samr
 */
@Component
@ConfigurationProperties(prefix = "asx.sso")
public class SsoAuthConfig
{
    /** 亚信统一认证平台基础地址 */
    private String baseUrl;

    /** SSO 登录页路径（兜底使用，当 getUrls 返回的 urlAddress 为空时用 baseUrl + loginPath 拼接） */
    private String loginPath = "/login/index";

    /**
     * license 证书路径（含 access_id/access_key/access_secret，文档§7.2）
     * 文件 tacs.cer 由亚信发放，统一放入 Samr-admin/src/main/resources/
     */
    private String licensePath;

    /** 本节点编号（app_id = license 证书中的 access_id 字段） */
    private String appId;

    /** SM4 加解密业务数据用的 access_secret（= license 证书中的 access_secret 字段，文档§7.4） */
    private String accessSecret;

    /** 系统标识 */
    private String systemCode = "XXGK";

    /** 回调端点路径（backUrl 用，亚信带 ticket 重定向到此，必须是后端端点） */
    private String callbackPath;

    /** 登出回调端点路径（亚信登出后重定向回来） */
    private String logoutCallbackPath;

    /** 反向登出端点路径（自然人，亚信反向调用本系统） */
    private String binLogoutPath;

    /** 反向登出端点路径（法人，亚信反向调用本系统） */
    private String corpBinLogoutPath;

    /** 本系统对外可访问的基础地址（拼接 backUrl 用，上线前替换为真实外网域名） */
    private String externalBaseUrl;

    /** 前端首页地址（SSO 成功后 302 重定向回前端） */
    private String frontHomeUrl;

    /** getUrls 接口等级（文档 §7.2 一类接口） */
    private String vlAuthList = "1.0";

    /** getTokenWithTicket 接口等级（文档 §7.2 二类接口） */
    private String vlAuthToken = "2.0";

    /** getNaturalUser / getCorpUser 接口等级（文档 §7.2 二类接口） */
    private String vlAuthCert = "2.0";

    /** delayToken 接口等级（文档 §7.2 二类接口） */
    private String vlRefreshToken = "2.0";

    /** logout 接口等级（文档 §7.2 二类接口） */
    private String vlLoginOut = "2.0";

    /** getNaturalToken 接口等级（文档 §7.2 三类接口） */
    private String vlNaturalToken = "3.0";

    /** getCorpToken 接口等级（文档 §7.2 三类接口） */
    private String vlCorpToken = "3.0";

    // ===== 拼接方法 =====

    /** 拼接完整 backUrl（亚信带 ticket 重定向到此） */
    public String getCallbackUrl()
    {
        return externalBaseUrl + callbackPath;
    }

    /** 拼接登出回调 URL */
    public String getLogoutCallbackUrl()
    {
        return externalBaseUrl + logoutCallbackPath;
    }

    /** 拼接反向登出 URL（自然人，亚信反向调用） */
    public String getBinLogoutUrl()
    {
        return externalBaseUrl + binLogoutPath;
    }

    /** 拼接反向登出 URL（法人，亚信反向调用） */
    public String getCorpBinLogoutUrl()
    {
        return externalBaseUrl + corpBinLogoutPath;
    }

    // ===== getter / setter =====

    public String getBaseUrl()
    {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl)
    {
        this.baseUrl = baseUrl;
    }

    public String getLoginPath()
    {
        return loginPath;
    }

    public void setLoginPath(String loginPath)
    {
        this.loginPath = loginPath;
    }

    /**
     * 获取 SSO 登录页面完整地址（兜底使用）
     * 优先用 getUrls 返回的 urlAddress，当其为空时用 baseUrl + loginPath 拼接
     */
    public String getLoginUrl()
    {
        return baseUrl + loginPath;
    }

    public String getLicensePath()
    {
        return licensePath;
    }

    public void setLicensePath(String licensePath)
    {
        this.licensePath = licensePath;
    }

    public String getAppId()
    {
        return appId;
    }

    public void setAppId(String appId)
    {
        this.appId = appId;
    }

    public String getAccessSecret()
    {
        return accessSecret;
    }

    public void setAccessSecret(String accessSecret)
    {
        this.accessSecret = accessSecret;
    }

    public String getSystemCode()
    {
        return systemCode;
    }

    public void setSystemCode(String systemCode)
    {
        this.systemCode = systemCode;
    }

    public String getCallbackPath()
    {
        return callbackPath;
    }

    public void setCallbackPath(String callbackPath)
    {
        this.callbackPath = callbackPath;
    }

    public String getLogoutCallbackPath()
    {
        return logoutCallbackPath;
    }

    public void setLogoutCallbackPath(String logoutCallbackPath)
    {
        this.logoutCallbackPath = logoutCallbackPath;
    }

    public String getBinLogoutPath()
    {
        return binLogoutPath;
    }

    public void setBinLogoutPath(String binLogoutPath)
    {
        this.binLogoutPath = binLogoutPath;
    }

    public String getCorpBinLogoutPath()
    {
        return corpBinLogoutPath;
    }

    public void setCorpBinLogoutPath(String corpBinLogoutPath)
    {
        this.corpBinLogoutPath = corpBinLogoutPath;
    }

    public String getExternalBaseUrl()
    {
        return externalBaseUrl;
    }

    public void setExternalBaseUrl(String externalBaseUrl)
    {
        this.externalBaseUrl = externalBaseUrl;
    }

    public String getFrontHomeUrl()
    {
        return frontHomeUrl;
    }

    public void setFrontHomeUrl(String frontHomeUrl)
    {
        this.frontHomeUrl = frontHomeUrl;
    }

    public String getVlAuthList()
    {
        return vlAuthList;
    }

    public void setVlAuthList(String vlAuthList)
    {
        this.vlAuthList = vlAuthList;
    }

    public String getVlAuthToken()
    {
        return vlAuthToken;
    }

    public void setVlAuthToken(String vlAuthToken)
    {
        this.vlAuthToken = vlAuthToken;
    }

    public String getVlAuthCert()
    {
        return vlAuthCert;
    }

    public void setVlAuthCert(String vlAuthCert)
    {
        this.vlAuthCert = vlAuthCert;
    }

    public String getVlRefreshToken()
    {
        return vlRefreshToken;
    }

    public void setVlRefreshToken(String vlRefreshToken)
    {
        this.vlRefreshToken = vlRefreshToken;
    }

    public String getVlLoginOut()
    {
        return vlLoginOut;
    }

    public void setVlLoginOut(String vlLoginOut)
    {
        this.vlLoginOut = vlLoginOut;
    }

    public String getVlNaturalToken()
    {
        return vlNaturalToken;
    }

    public void setVlNaturalToken(String vlNaturalToken)
    {
        this.vlNaturalToken = vlNaturalToken;
    }

    public String getVlCorpToken()
    {
        return vlCorpToken;
    }

    public void setVlCorpToken(String vlCorpToken)
    {
        this.vlCorpToken = vlCorpToken;
    }
}
