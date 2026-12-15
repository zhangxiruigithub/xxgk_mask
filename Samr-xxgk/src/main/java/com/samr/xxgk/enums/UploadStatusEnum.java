package com.samr.xxgk.enums;

public enum UploadStatusEnum {
    UPLOADING(0, "上传中"),
    COMPLETED(1, "已完成"),
    FAILED(2, "上传失败");

    private final Integer code;
    private final String desc;

    UploadStatusEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public Integer getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    public static String getDescByCode(Integer code) {
        for (UploadStatusEnum e : values()) {
            if (e.code.equals(code)) {
                return e.desc;
            }
        }
        return null;
    }
}