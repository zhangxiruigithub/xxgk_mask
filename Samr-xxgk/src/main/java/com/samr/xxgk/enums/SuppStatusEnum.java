package com.samr.xxgk.enums;

/**
 * 补正子状态枚举
 * 对应数据字典 dict_type = supp_status
 * code 值与 sys_dict_data.dict_value 完全一致
 */
public enum SuppStatusEnum {

    WAIT_SUPP("WAIT_SUPP", "待补正"),
    SUPP_COMPLETED("SUPP_COMPLETED", "已补正"),
    SUPP_OVERDUE("SUPP_OVERDUE", "已逾期");

    private final String code;
    private final String info;

    SuppStatusEnum(String code, String info) {
        this.code = code;
        this.info = info;
    }

    public String getCode() {
        return code;
    }

    public String getInfo() {
        return info;
    }

    public static SuppStatusEnum getByCode(String code) {
        for (SuppStatusEnum status : values()) {
            if (status.code.equals(code)) {
                return status;
            }
        }
        return null;
    }
}
