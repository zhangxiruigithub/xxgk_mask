package com.samr.xxgk.dto;

import lombok.Data;

/**
 * @author zhang
 * @since 2026/5/15 09:53
 */
@Data
public class SsoLoginRequest {
    /** 用户名/统一社会信用代码 */
    private String username;

    /** 密码（实际上SSO统一认证，可能只需要票据） */
    private String password;

    /** 认证类型：PERSONAL-个人，ENTERPRISE-企业 */
    private String authType;

    /** SSO票据（如果使用票据认证） */
    private String ticket;

    /** 系统代码 */
    private String systemCode;
}
