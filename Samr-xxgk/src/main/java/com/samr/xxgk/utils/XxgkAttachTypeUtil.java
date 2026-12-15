package com.samr.xxgk.utils;

import java.util.Locale;
import com.samr.xxgk.enums.AttachTypeEnum;

/**
 * ============================================================================
 * XxgkAttachTypeUtil —— 附件类型归一化与合法性校验（F-05-013）
 * ============================================================================
 *
 * 背景：上传接口的 attachType 由前端传入，若不归一化会出现：
 *   ① 小写/带空格（id_card）绕过证件分支，导致证件图片不加水印；
 *   ② 非法值被原样落库到 XXGK_ATTACH.ATTACH_TYPE，并通过 isOuterVisible 判定为 0，
 *      造成外网不可见等隐性错误。
 *
 * 约定：Controller 在入口处调用 {@link #requireValid(String)} 得到唯一合法值，
 *      该值贯穿 doUpload、saveAttachIfNeed、insertTemp 与可见性判断。
 * ============================================================================
 */
public final class XxgkAttachTypeUtil
{
    /** 非法附件类型统一提示（前后端可见文案） */
    public static final String MSG_INVALID_TYPE = "附件类型不合法，请重新上传";
    /** 身份证拒收统一提示（与前端一致） */
    public static final String MSG_IDCARD_INVALID = "身份证仅支持 JPG/PNG 格式图片，单文件不超过 10MB";
    /** 营业执照拒收统一提示（与前端一致） */
    public static final String MSG_LICENSE_INVALID = XxgkPdfValidateUtil.MSG_LICENSE_INVALID;

    private XxgkAttachTypeUtil()
    {
    }

    /**
     * 归一化：去首尾空格 + 转大写；null 返回空串。
     */
    public static String normalize(String attachType)
    {
        return attachType == null ? "" : attachType.trim().toUpperCase(Locale.ROOT);
    }

    /**
     * 是否在 {@link AttachTypeEnum} 白名单内。
     */
    public static boolean isValid(String attachType)
    {
        String code = normalize(attachType);
        if (code.isEmpty())
        {
            return false;
        }
        for (AttachTypeEnum item : AttachTypeEnum.values())
        {
            if (item.getCode().equals(code))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * 归一化并校验；不在枚举内直接抛 IllegalArgumentException（调用方转业务提示）。
     *
     * @return 归一化后的合法 attachType
     */
    public static String requireValid(String attachType)
    {
        String code = normalize(attachType);
        if (!isValid(code))
        {
            throw new IllegalArgumentException(MSG_INVALID_TYPE);
        }
        return code;
    }

    /**
     * 是否为证件类附件（身份证 / 营业执照）。
     */
    public static boolean isCertificate(String attachType)
    {
        String code = normalize(attachType);
        return AttachTypeEnum.ID_CARD.getCode().equals(code)
                || AttachTypeEnum.ENT_LICENSE.getCode().equals(code);
    }

    /**
     * 按证件类型返回拒收提示。
     */
    public static String messageOf(String attachType)
    {
        return AttachTypeEnum.ID_CARD.getCode().equals(normalize(attachType))
                ? MSG_IDCARD_INVALID : MSG_LICENSE_INVALID;
    }
}
