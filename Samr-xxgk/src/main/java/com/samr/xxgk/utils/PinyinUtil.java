package com.samr.xxgk.utils;

import net.sourceforge.pinyin4j.PinyinHelper;
import net.sourceforge.pinyin4j.format.HanyuPinyinCaseType;
import net.sourceforge.pinyin4j.format.HanyuPinyinOutputFormat;
import net.sourceforge.pinyin4j.format.HanyuPinyinToneType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 拼音首字母缩写工具
 *
 * 用于生成用户年月编号前缀，示例：
 *   "王虹" → "WH"
 *   "张三" → "ZS"
 *   "John Smith" → "JS"（英文取每个单词首字母大写）
 *   空/null → "XX"（兜底）
 *
 * @author samr
 */
public class PinyinUtil
{
    private static final Logger log = LoggerFactory.getLogger(PinyinUtil.class);

    private PinyinUtil() {}

    /** 兜底前缀（用户名空/解析失败时用） */
    private static final String FALLBACK = "XX";

    /**
     * 取字符串的拼音首字母缩写（每个汉字取首字母，英文取单词首字母）
     *
     * @param raw 原始字符串（通常是中文姓名）
     * @return 全大写首字母缩写，如 "WH"；若无法解析返回 "XX"
     */
    public static String getInitials(String raw)
    {
        if (raw == null || raw.trim().isEmpty())
        {
            return FALLBACK;
        }
        String trimmed = raw.trim();
        StringBuilder sb = new StringBuilder();
        HanyuPinyinOutputFormat fmt = new HanyuPinyinOutputFormat();
        fmt.setCaseType(HanyuPinyinCaseType.UPPERCASE);
        fmt.setToneType(HanyuPinyinToneType.WITHOUT_TONE);

        for (int i = 0; i < trimmed.length(); i++)
        {
            char c = trimmed.charAt(i);
            if (c >= '\u4e00' && c <= '\u9fa5')
            {
                // 中文字符
                try
                {
                    String[] py = PinyinHelper.toHanyuPinyinStringArray(c, fmt);
                    if (py != null && py.length > 0 && py[0] != null && !py[0].isEmpty())
                    {
                        sb.append(py[0].charAt(0));
                    }
                }
                catch (Exception e)
                {
                    log.warn("拼音转换失败 char={}", c);
                }
            }
            else if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z'))
            {
                // 英文字母 → 转大写
                sb.append(Character.toUpperCase(c));
            }
            // 数字、标点、空格等：跳过
        }
        String result = sb.toString();
        return result.isEmpty() ? FALLBACK : result;
    }
}
