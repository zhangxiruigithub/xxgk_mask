package com.samr.xxgk.enums;

/**
 * 优先级枚举
 * 对应数据字典 dict_type = priority
 * code 值与 sys_dict_data.dict_value 完全一致
 */
public enum PriorityEnum {

    URGENT("9", "紧急"),
    NORMAL("1", "普通");

    private final String code;
    private final String info;

    PriorityEnum(String code, String info) {
        this.code = code;
        this.info = info;
    }

    public String getCode() {
        return code;
    }

    public String getInfo() {
        return info;
    }

    public static PriorityEnum getByCode(String code) {
        for (PriorityEnum priority : values()) {
            if (priority.code.equals(code)) {
                return priority;
            }
        }
        return null;
    }
}
