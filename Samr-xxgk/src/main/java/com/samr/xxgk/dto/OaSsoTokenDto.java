package com.samr.xxgk.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.io.Serializable;

/**
 * 竹云OA SSO Token响应对象
 *
 * 对应示例中的BambooSSOToken类
 *
 * @author samr
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class OaSsoTokenDto implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 访问令牌 */
    private String access_token;

    /** 刷新令牌 */
    private String refresh_token;

    /** 用户唯一标识 */
    private String uid;

    /** 令牌有效期（秒） */
    private Long expires_in;

    /** 错误码 */
    private String errcode;

    /** 错误信息 */
    private String msg;

    public String getAccess_token()
    {
        return access_token;
    }

    public void setAccess_token(String access_token)
    {
        this.access_token = access_token;
    }

    public String getRefresh_token()
    {
        return refresh_token;
    }

    public void setRefresh_token(String refresh_token)
    {
        this.refresh_token = refresh_token;
    }

    public String getUid()
    {
        return uid;
    }

    public void setUid(String uid)
    {
        this.uid = uid;
    }

    public Long getExpires_in()
    {
        return expires_in;
    }

    public void setExpires_in(Long expires_in)
    {
        this.expires_in = expires_in;
    }

    public String getErrcode()
    {
        return errcode;
    }

    public void setErrcode(String errcode)
    {
        this.errcode = errcode;
    }

    public String getMsg()
    {
        return msg;
    }

    public void setMsg(String msg)
    {
        this.msg = msg;
    }
}
