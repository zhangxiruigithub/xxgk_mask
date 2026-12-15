package com.samr.xxgk.utils;

/**
 * 敏感信息脱敏工具类（静态方法，无状态）
 *
 * 脱敏规则参考：
 * - 系统框架 前端 dict-tag 显示规范
 * - 测试代码 XxgkUserServiceImplTest / XxgkUserMapperTest 中的期望格式
 *
 * 只做脱敏展示，不涉及加密存储（SM 加密由 xxgk 业务层处理）
 */
public class DesensitizeUtils
{
    private DesensitizeUtils() {}

    /**
     * 身份证号脱敏
     * - 18 位：前 4 后 4，中间 10 个 * → 1101**********1234
     * - 15 位：前 3 后 3，中间 9 个 *  → 110*********123
     * - 其他长度：前 2 后 2，中间全 *
     */
    public static String idCard(String idCard)
    {
        if (idCard == null || idCard.length() < 6)
        {
            return idCard;
        }
        int len = idCard.length();
        int head, tail;
        if (len == 18)      { head = 4; tail = 4; }
        else if (len == 15) { head = 3; tail = 3; }
        else                { head = 2; tail = 2; }
        return maskMiddle(idCard, head, tail);
    }

    /**
     * 手机号脱敏
     * - 11 位：前 3 后 4，中间 4 个 * → 138****8000
     * - 其他长度：前 2 后 2
     */
    public static String phone(String phone)
    {
        if (phone == null || phone.length() < 7)
        {
            return phone;
        }
        if (phone.length() == 11)
        {
            return maskMiddle(phone, 3, 4);
        }
        return maskMiddle(phone, 2, 2);
    }

    /**
     * 邮箱脱敏：首字符**@后半部分 → z***@qq.com
     */
    public static String email(String email)
    {
        if (email == null)
        {
            return email;
        }
        int at = email.indexOf('@');
        if (at <= 1)
        {
            return email;
        }
        return email.charAt(0) + "***" + email.substring(at);
    }

    /**
     * 姓名脱敏：保留第一个字，其余 * → 张**
     */
    public static String name(String name)
    {
        if (name == null || name.length() <= 1)
        {
            return name;
        }
        return name.charAt(0) + repeat('*', name.length() - 1);
    }

    /**
     * 通用中间打码：保留前 head + 后 tail，中间替换为 *
     */
    public static String maskMiddle(String src, int head, int tail)
    {
        if (src == null)
        {
            return null;
        }
        int len = src.length();
        if (head + tail >= len)
        {
            return repeat('*', len);
        }
        StringBuilder sb = new StringBuilder(len);
        sb.append(src, 0, head);
        sb.append(repeat('*', len - head - tail));
        sb.append(src.substring(len - tail));
        return sb.toString();
    }

    private static String repeat(char c, int count)
    {
        StringBuilder sb = new StringBuilder(count);
        for (int i = 0; i < count; i++)
        {
            sb.append(c);
        }
        return sb.toString();
    }
}
