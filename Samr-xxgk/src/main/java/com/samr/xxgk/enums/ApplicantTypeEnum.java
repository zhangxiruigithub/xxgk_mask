package com.samr.xxgk.enums;

public enum ApplicantTypeEnum {

    NATURAL("NATURAL", "自然人用户"),
    CORP("CORP", "企业用户");

    private final String code;
    private final String info;

    ApplicantTypeEnum(String code, String info) {
        this.code = code;
        this.info = info;
    }

    public String getCode() {
        return code;
    }

    public String getInfo() {
        return info;
    }

    public static ApplicantTypeEnum getByCode(String code) {
        for (ApplicantTypeEnum type : values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        return null;
    }
}
