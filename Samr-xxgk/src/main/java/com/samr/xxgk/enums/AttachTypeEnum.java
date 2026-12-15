package com.samr.xxgk.enums;

/**
 * 附件类型枚举
 *
 * outerVisible 表示该类型附件是否对外网申请人可见（写入 XXGK_ATTACH.DISPLAY_FLG）：
 *   1 可见 —— 申请人自己上传的材料 + 需要送达申请人的文书（补正通知、答复书、延期告知书）
 *   0 不可见 —— 仅内网可见的内部文书（征询函、联合发文征求意见函、申请书PDF）
 * 判断统一走 isOuterVisible()，避免在 Service/Controller 里散落类型字面量和 1/0 硬编码。
 */
public enum AttachTypeEnum {
    ID_CARD("ID_CARD", "身份证", true),
    ENT_LICENSE("ENT_LICENSE", "营业执照", true),
    APPLY_MAT("APPLY_MAT", "申请材料", true),
    SUPPLEMENT_DOC("SUPPLEMENT_DOC", "补正通知", true),
    SUPPLEMENT_MAT("SUPPLEMENT_MAT", "补正材料", true),
    ANSWER_DOC("ANSWER_DOC", "答复书", true),
    CONSULT_DOC("CONSULT_DOC", "征询函", false),
    CO_ISSUE_CONSULT_DOC("CO_ISSUE_CONSULT_DOC", "联合发文征求意见函", false),
    EXTEND_DOC("EXTEND_DOC", "延期告知书", true);

    private final String code;
    private final String desc;
    /** 是否对外网申请人可见（true=DISPLAY_FLG 1，false=0） */
    private final boolean outerVisible;

    AttachTypeEnum(String code, String desc, boolean outerVisible) {
        this.code = code;
        this.desc = desc;
        this.outerVisible = outerVisible;
    }

    public String getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    public boolean isOuterVisible() {
        return outerVisible;
    }

    public static String getDescByCode(String code) {
        for (AttachTypeEnum e : values()) {
            if (e.code.equals(code)) {
                return e.desc;
            }
        }
        return null;
    }

    /**
     * 判断指定附件类型是否对外网申请人可见
     *
     * 未知类型（含 null、APPLY_PDF 等未纳入枚举的类型）一律返回 false：
     * 对外开放采取保守策略，新增类型必须显式登记后才对外可见。
     *
     * @param code 附件类型编码
     * @return true=外网可见（DISPLAY_FLG=1）
     */
    public static boolean isOuterVisible(String code) {
        for (AttachTypeEnum e : values()) {
            if (e.code.equals(code)) {
                return e.outerVisible;
            }
        }
        return false;
    }
}
