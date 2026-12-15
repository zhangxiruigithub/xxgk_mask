package com.samr.xxgk.enums;

public enum AttachSourceEnum {
    APPLICANT("APPLICANT", "申请人上传"),
    HANDLER("HANDLER", "办件人上传"),
    SYSTEM("SYSTEM", "系统生成");

    private final String code;
    private final String desc;

    AttachSourceEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public String getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    public static String getDescByCode(String code) {
        for (AttachSourceEnum e : values()) {
            if (e.code.equals(code)) {
                return e.desc;
            }
        }
        return null;
    }
}