package com.samr.xxgk.enums;

/**
 * 申请单状态枚举
 * 对应数据字典 dict_type = apply_status
 * code 值与 sys_dict_data.dict_value 完全一致
 */
public enum ApplySourceEnum {

    MAIL("MAIL", "邮寄"),
    WINDOW("WINDOW", "窗口录入"),
    WEBSITE("WEBSITE", "在线系统申请"),
    EMAIL("EMAIL", "电子邮件"),
    OTHER("OTHER", "其它");

    private final String code;
    private final String info;

    ApplySourceEnum(String code, String info) {
        this.code = code;
        this.info = info;
    }

    public String getCode() {
        return code;
    }

    public String getInfo() {
        return info;
    }

    public static ApplySourceEnum getByCode(String code) {
        for (ApplySourceEnum status : values()) {
            if (status.code.equals(code)) {
                return status;
            }
        }
        return null;
    }
}
