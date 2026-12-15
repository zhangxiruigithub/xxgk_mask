package com.samr.common.constant;

/**
 * 缓存的key 常量
 * 
 * @author samr
 */
public class CacheConstants
{
    /**
     * 登录用户 redis key
     */
    public static final String LOGIN_TOKEN_KEY = "login_tokens:";

    /**
     * 登录用户 userId → uuid Set 索引 key（三方安全测试踢下线用，双 key 索引）
     * 格式：login_user_index:{userId} → Set<uuid>
     * updated by zhangxl on 20261027
     * updated by zhangxl on 20261029 前缀从 login_tokens:user: 改为 login_user_index:，
     *   避免 SysUserOnlineController 用 KEYS login_tokens:* 扫到 Set 类型索引导致 WRONGTYPE
     */
    public static final String LOGIN_TOKEN_USER_KEY = "login_user_index:";

    /**
     * 验证码 redis key
     */
    public static final String CAPTCHA_CODE_KEY = "captcha_codes:";

    /**
     * 参数管理 cache key
     */
    public static final String SYS_CONFIG_KEY = "sys_config:";

    /**
     * 字典管理 cache key
     */
    public static final String SYS_DICT_KEY = "sys_dict:";

    /**
     * 防重提交 redis key
     */
    public static final String REPEAT_SUBMIT_KEY = "repeat_submit:";

    /**
     * 限流 redis key
     */
    public static final String RATE_LIMIT_KEY = "rate_limit:";

    /**
     * 登录账户密码错误次数 redis key
     */
    public static final String PWD_ERR_CNT_KEY = "pwd_err_cnt:";
}
