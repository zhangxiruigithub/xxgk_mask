package com.samr.xxgk.enums;

/**
 * 征询子状态枚举
 * 对应数据字典 dict_type = consult_status
 * code 值与 sys_dict_data.dict_value 完全一致
 */
public enum ConsultStatusEnum {

    CONSULTING("CONSULTING", "征询中"),
    CONSULT_REPLIED("CONSULT_REPLIED", "收到答复"),
    CONSULT_OVERDUE("CONSULT_OVERDUE", "征询逾期");

    private final String code;
    private final String info;

    ConsultStatusEnum(String code, String info) {
        this.code = code;
        this.info = info;
    }

    public String getCode() {
        return code;
    }

    public String getInfo() {
        return info;
    }

    public static ConsultStatusEnum getByCode(String code) {
        for (ConsultStatusEnum status : values()) {
            if (status.code.equals(code)) {
                return status;
            }
        }
        return null;
    }
}
