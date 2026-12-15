package com.samr.xxgk.enums;

/**
 * 撤销子状态枚举
 * 对应数据字典 dict_type = revoke_status
 * code 值与 sys_dict_data.dict_value 完全一致
 */
public enum RevokeStatusEnum {

    NEGO_REVOKE("NEGO_REVOKE", "协商撤销"),
    REVOKED("REVOKED", "已撤销");

    private final String code;
    private final String info;

    RevokeStatusEnum(String code, String info) {
        this.code = code;
        this.info = info;
    }

    public String getCode() {
        return code;
    }

    public String getInfo() {
        return info;
    }

    public static RevokeStatusEnum getByCode(String code) {
        for (RevokeStatusEnum status : values()) {
            if (status.code.equals(code)) {
                return status;
            }
        }
        return null;
    }
}
