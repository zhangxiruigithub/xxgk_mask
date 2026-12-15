package com.samr.xxgk.utils;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * XxgkAttachTypeUtil 单元测试（F-05-013 复审 R2-B01）
 *
 * 覆盖：三种归一化取值、非法值拒收、证件类判定、拒收文案。
 */
class XxgkAttachTypeUtilTest
{
    @Test
    @DisplayName("normalize - 小写 / 前后空格 / 正常值三种取值归一化一致")
    void normalizeThreeVariants()
    {
        assertEquals("ID_CARD", XxgkAttachTypeUtil.normalize("id_card"));
        assertEquals("ID_CARD", XxgkAttachTypeUtil.normalize("  ID_CARD  "));
        assertEquals("ID_CARD", XxgkAttachTypeUtil.normalize("ID_CARD"));
        assertEquals("ENT_LICENSE", XxgkAttachTypeUtil.normalize(" ent_license "));
        assertEquals("", XxgkAttachTypeUtil.normalize(null));
    }

    @Test
    @DisplayName("requireValid - 归一化后合法值通过，返回统一大写编码")
    void requireValidPass()
    {
        assertEquals("ID_CARD", XxgkAttachTypeUtil.requireValid(" id_card "));
        assertEquals("ENT_LICENSE", XxgkAttachTypeUtil.requireValid("ENT_LICENSE"));
        assertEquals("APPLY_MAT", XxgkAttachTypeUtil.requireValid("apply_mat"));
    }

    @Test
    @DisplayName("requireValid - 枚举外取值 / 空值直接拒收")
    void requireValidRejectInvalid()
    {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> XxgkAttachTypeUtil.requireValid("IDCARD"));
        assertEquals(XxgkAttachTypeUtil.MSG_INVALID_TYPE, ex.getMessage());

        assertThrows(IllegalArgumentException.class, () -> XxgkAttachTypeUtil.requireValid("APPLY_PDF"));
        assertThrows(IllegalArgumentException.class, () -> XxgkAttachTypeUtil.requireValid(""));
        assertThrows(IllegalArgumentException.class, () -> XxgkAttachTypeUtil.requireValid(null));
    }

    @Test
    @DisplayName("isCertificate - 仅身份证/营业执照为 true，大小写无关")
    void isCertificate()
    {
        assertTrue(XxgkAttachTypeUtil.isCertificate("id_card"));
        assertTrue(XxgkAttachTypeUtil.isCertificate(" ENT_LICENSE "));
        assertFalse(XxgkAttachTypeUtil.isCertificate("APPLY_MAT"));
        assertFalse(XxgkAttachTypeUtil.isCertificate(null));
    }

    @Test
    @DisplayName("isValid / messageOf - 判定与文案")
    void isValidAndMessage()
    {
        assertTrue(XxgkAttachTypeUtil.isValid("answer_doc"));
        assertFalse(XxgkAttachTypeUtil.isValid("SOMETHING"));
        assertEquals(XxgkAttachTypeUtil.MSG_IDCARD_INVALID, XxgkAttachTypeUtil.messageOf("ID_CARD"));
        assertEquals(XxgkPdfValidateUtil.MSG_LICENSE_INVALID, XxgkAttachTypeUtil.messageOf("ENT_LICENSE"));
    }
}
