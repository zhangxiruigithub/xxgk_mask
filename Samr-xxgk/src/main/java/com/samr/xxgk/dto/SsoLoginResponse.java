package com.samr.xxgk.dto;

import lombok.Data;

/**
 * @author zhang
 * @since 2026/5/15 09:53
 */

@Data
public class SsoLoginResponse {
    /** 状态码：200-成功 */
    private Integer code;

    /** 提示信息 */
    private String message;

    /** 数据 */
    private SsoUserInfoDto data;

    /** SSO会话ID */
    private String sessionId;

    public boolean isSuccess() {
        return code != null && code == 200;
    }

}
