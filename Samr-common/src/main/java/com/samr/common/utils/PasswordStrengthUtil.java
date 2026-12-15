package com.samr.common.utils;

/**
 * 密码复杂度校验工具
 *
 * 校验规则（三方安全测试要求）：
 *   ① 长度 ≥ 8 位
 *   ② 大写、小写、数字、特殊字符 4 类中至少 3 类
 *   ③ 密码不得等于用户名，也不得包含用户名（大小写不敏感）
 *
 * @author samr
 */
// updated by zhangxl on 20261027 三方安全测试要求新建密码复杂度校验工具：≥8位 + 4种字符类型至少3种 + 不得含用户名；仅对原生密码登录用户生效，SSO 用户不走此逻辑
public class PasswordStrengthUtil
{
    private PasswordStrengthUtil() {}

    /**
     * 校验密码强度
     *
     * @param password 待校验密码（明文）
     * @param username 关联的登录用户名（用于排除"密码包含用户名"场景），可为 null
     * @return 空字符串表示通过；非空返回具体错误提示
     */
    public static String validate(String password, String username)
    {
        if (password == null || password.length() < 8)
        {
            return "密码长度不能少于8位";
        }

        // 规则 ③：密码不能等于用户名或包含用户名
        if (username != null && !username.isEmpty())
        {
            if (password.equalsIgnoreCase(username))
            {
                return "密码不能与用户名相同";
            }
            if (password.toLowerCase().contains(username.toLowerCase()))
            {
                return "密码不能包含用户名";
            }
        }

        // 规则 ②：统计字符类别数
        int types = 0;
        if (password.matches(".*[a-z].*"))         types++;
        if (password.matches(".*[A-Z].*"))         types++;
        if (password.matches(".*\\d.*"))           types++;
        if (password.matches(".*[^a-zA-Z0-9].*"))  types++;
        if (types < 3)
        {
            return "密码必须包含大写字母、小写字母、数字、特殊字符中至少3种";
        }

        return "";
    }
}
