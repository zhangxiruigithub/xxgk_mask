package com.samr.xxgk.constant;

/**
 * 亚信统一身份认证平台接口常量（对齐文档基线）
 *
 * 文档依据：统一身份认证对接资料整理.md §5.1、§1.4
 *
 * @author samr
 */
public final class SsoApiConstants
{
    private SsoApiConstants() {}

    // ===== RESTful 端点路径 =====
    /** 获取服务目录列表服务 */
    public static final String PATH_AUTH_LIST = "/sso/v1/authList";
    /** 获取登录令牌服务 */
    public static final String PATH_AUTH_TOKEN = "/sso/v1/authToken";
    /** 获取用户信息服务（自然人和法人共用） */
    public static final String PATH_AUTH_CERT = "/sso/v1/authCert";
    /** 令牌延期服务 */
    public static final String PATH_REFRESH_TOKEN = "/sso/v1/refreshToken";
    /** 用户登出服务 */
    public static final String PATH_LOGIN_OUT = "/sso/v1/loginOut";
    /** 获取通讯证书服务 */
    public static final String PATH_SECURITY_CERT = "/sso/v1/securityCert";

    // ===== 响应码=====
    /** 认证成功 */
    public static final String CODE_AUTH_SUCCESS = "80000";
    /** 用户中心成功 / 失败 */
    public static final String CODE_USER_CENTER_SUCCESS = "90000";
    /** 实名通过 */
    public static final String CODE_REAL_SUCCESS = "70000";

    // ===== 请求头字段 =====
    /** 节点ID（app_id） */
    public static final String HEADER_APP_ID = "app_id";
    /** 时间戳 */
    public static final String HEADER_TIME_STAMP = "time_stamp";
    /** 接口级别 */
    public static final String HEADER_V = "v";

    // ===== 接口安全等级 =====
    /** 一类接口：仅 HTTPS */
    public static final String VL_1_0 = "1.0";
    /** 二类接口：HTTPS + 散列 + 签名 */
    public static final String VL_2_0 = "2.0";
    /** 三类接口：HTTPS + 散列 + 签名 + 加密 */
    public static final String VL_3_0 = "3.0";

    // ===== 服务地址码 =====
    /** 自然人注册地址服务 */
    public static final String KEY_ACL101 = "ACL101";
    /** 自然人登录地址服务 */
    public static final String KEY_ACL102 = "ACL102";
    /** 自然人登出地址服务 */
    public static final String KEY_ACL103 = "ACL103";
    /** 自然人隐性登录地址服务 */
    public static final String KEY_ACL105 = "ACL105";
    /** 自然人是否已经登录服务 */
    public static final String KEY_ACL106 = "ACL106";
    /** 法人注册地址服务 */
    public static final String KEY_ACL201 = "ACL201";
    /** 法人登录地址服务 */
    public static final String KEY_ACL202 = "ACL202";
    /** 法人登出地址服务 */
    public static final String KEY_ACL203 = "ACL203";
    /** 法人隐性登录地址服务 */
    public static final String KEY_ACL205 = "ACL205";
    /** 法人判断是否登录地址服务 */
    public static final String KEY_ACL206 = "ACL206";

    // ===== ticket 返回结果=====
    /** 信任传递功能关闭 */
    public static final String TICKET_TRUST_DISABLED = "-1";
}
