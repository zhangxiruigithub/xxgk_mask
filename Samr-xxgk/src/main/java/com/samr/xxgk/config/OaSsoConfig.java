package com.samr.xxgk.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "oa.sso")
public class OaSsoConfig
{
    private String authorizeUrl;
    private String tokenUrl;
    private String userinfoUrl;
    private String redirectUri;
    private String clientId;
    private String clientSecret;
    
    // 新增配置项
    private String codeKey = "code";
    private String accessTokenKey = "access_token";
    private String refreshTokenKey = "refresh_token";
    private String ssoUrl;
    private String appId;
    private String refreshTokenUrl;
    private String tokenInfoUrl;
    private String revokeTokenUrl;
    private String checkTokenValidUrl;

    /** 前端访问地址（用于SSO认证成功后重定向回前端） */
    private String frontUrl;

    public String getFrontUrl()
    {
        return frontUrl;
    }

    public void setFrontUrl(String frontUrl)
    {
        this.frontUrl = frontUrl;
    }

    public String getAuthorizeUrl()
    {
        return authorizeUrl;
    }

    public void setAuthorizeUrl(String authorizeUrl)
    {
        this.authorizeUrl = authorizeUrl;
    }

    public String getTokenUrl()
    {
        return tokenUrl;
    }

    public void setTokenUrl(String tokenUrl)
    {
        this.tokenUrl = tokenUrl;
    }

    public String getUserinfoUrl()
    {
        return userinfoUrl;
    }

    public void setUserinfoUrl(String userinfoUrl)
    {
        this.userinfoUrl = userinfoUrl;
    }

    public String getRedirectUri()
    {
        return redirectUri;
    }

    public void setRedirectUri(String redirectUri)
    {
        this.redirectUri = redirectUri;
    }

    public String getClientId()
    {
        return clientId;
    }

    public void setClientId(String clientId)
    {
        this.clientId = clientId;
    }

    public String getClientSecret()
    {
        return clientSecret;
    }

    public void setClientSecret(String clientSecret)
    {
        this.clientSecret = clientSecret;
    }

    public String getCodeKey()
    {
        return codeKey;
    }

    public void setCodeKey(String codeKey)
    {
        this.codeKey = codeKey;
    }

    public String getAccessTokenKey()
    {
        return accessTokenKey;
    }

    public void setAccessTokenKey(String accessTokenKey)
    {
        this.accessTokenKey = accessTokenKey;
    }

    public String getRefreshTokenKey()
    {
        return refreshTokenKey;
    }

    public void setRefreshTokenKey(String refreshTokenKey)
    {
        this.refreshTokenKey = refreshTokenKey;
    }

    public String getSsoUrl()
    {
        return ssoUrl;
    }

    public void setSsoUrl(String ssoUrl)
    {
        this.ssoUrl = ssoUrl;
    }

    public String getAppId()
    {
        return appId;
    }

    public void setAppId(String appId)
    {
        this.appId = appId;
    }

    public String getRefreshTokenUrl()
    {
        return refreshTokenUrl;
    }

    public void setRefreshTokenUrl(String refreshTokenUrl)
    {
        this.refreshTokenUrl = refreshTokenUrl;
    }

    public String getTokenInfoUrl()
    {
        return tokenInfoUrl;
    }

    public void setTokenInfoUrl(String tokenInfoUrl)
    {
        this.tokenInfoUrl = tokenInfoUrl;
    }

    public String getRevokeTokenUrl()
    {
        return revokeTokenUrl;
    }

    public void setRevokeTokenUrl(String revokeTokenUrl)
    {
        this.revokeTokenUrl = revokeTokenUrl;
    }

    public String getCheckTokenValidUrl()
    {
        return checkTokenValidUrl;
    }

    public void setCheckTokenValidUrl(String checkTokenValidUrl)
    {
        this.checkTokenValidUrl = checkTokenValidUrl;
    }

    public String getAuthorizeFullUrl()
    {
        return getAuthorizeFullUrl(null);
    }

    /**
     * 构建 OAuth2.0 授权码请求 URL（对齐 v0.1 文档示例）
     * 参数顺序：client_id → response_type → redirect_uri → state
     * 注意：v0.1 不要求 scope 参数，redirect_uri 不需要额外 URL 编码（值在配置中已处理）
     */
    public String getAuthorizeFullUrl(String state)
    {
        StringBuilder url = new StringBuilder(authorizeUrl);
        url.append("?client_id=").append(clientId);
        url.append("&response_type=code");
        url.append("&redirect_uri=").append(redirectUri);
        if (state != null && !state.isEmpty())
        {
            url.append("&state=").append(state);
        }
        return url.toString();
    }
}
