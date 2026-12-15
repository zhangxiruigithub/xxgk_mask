package com.samr.xxgk.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.io.Serializable;

/**
 * 竹云 OA Token 信息响应对象
 * 对应 v0.1 文档 getTokenInfo 接口返回值
 *
 * @author samr
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class OaTokenInfoDto implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 用户唯一标识 */
    private String uid;

    /** 创建时间（秒） */
    private Long createDate;

    /** 到期时间（秒） */
    private Long expireDate;

    /** 错误码（不存在表示成功） */
    private String errcode;

    /** 错误信息 */
    private String msg;

    // ===== 兼容字段（旧代码还在用）=====

    /**
     * @deprecated 请直接检查 errcode 是否为 null
     */
    @Deprecated
    public Boolean getValid()
    {
        return errcode == null || errcode.isEmpty();
    }

    /**
     * @deprecated v0.1 getTokenInfo 不返回此字段
     */
    @Deprecated
    private String client_id;

    /**
     * @deprecated v0.1 getTokenInfo 不返回此字段
     */
    @Deprecated
    private String token_type;

    /**
     * @deprecated v0.1 getTokenInfo 不返回此字段
     */
    @Deprecated
    private Long expires_in;

    /**
     * @deprecated v0.1 getTokenInfo 不返回此字段
     */
    @Deprecated
    private Long issued_at;

    /**
     * @deprecated v0.1 getTokenInfo 不返回此字段
     */
    @Deprecated
    private Long expires_at;

    /**
     * @deprecated v0.1 getTokenInfo 不返回此字段
     */
    @Deprecated
    private String scope;

    // ===== standard getters and setters =====

    public String getUid()
    {
        return uid;
    }

    public void setUid(String uid)
    {
        this.uid = uid;
    }

    public Long getCreateDate()
    {
        return createDate;
    }

    public void setCreateDate(Long createDate)
    {
        this.createDate = createDate;
    }

    public Long getExpireDate()
    {
        return expireDate;
    }

    public void setExpireDate(Long expireDate)
    {
        this.expireDate = expireDate;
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

    @Deprecated
    public String getClient_id()
    {
        return client_id;
    }

    @Deprecated
    public void setClient_id(String client_id)
    {
        this.client_id = client_id;
    }

    @Deprecated
    public String getToken_type()
    {
        return token_type;
    }

    @Deprecated
    public void setToken_type(String token_type)
    {
        this.token_type = token_type;
    }

    @Deprecated
    public Long getExpires_in()
    {
        return expires_in;
    }

    @Deprecated
    public void setExpires_in(Long expires_in)
    {
        this.expires_in = expires_in;
    }

    @Deprecated
    public Long getIssued_at()
    {
        return issued_at;
    }

    @Deprecated
    public void setIssued_at(Long issued_at)
    {
        this.issued_at = issued_at;
    }

    @Deprecated
    public Long getExpires_at()
    {
        return expires_at;
    }

    @Deprecated
    public void setExpires_at(Long expires_at)
    {
        this.expires_at = expires_at;
    }

    @Deprecated
    public String getScope()
    {
        return scope;
    }

    @Deprecated
    public void setScope(String scope)
    {
        this.scope = scope;
    }
}
