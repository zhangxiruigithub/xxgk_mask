package com.samr.xxgk.enums;

/**
 * 办理单主状态枚举
 * 对应数据字典 dict_type = proc_order_status
 * code 值与 sys_dict_data.dict_value 完全一致
 */
public enum ProcOrderStatusEnum {

    TRANSFERRED("TRANSFERRED", "已分拨"),
    PROCESSING("PROCESSING", "处理中"),
    ANSWERED("ANSWERED", "已答复"),
    REVOKED("REVOKED", "已撤销"),
    FINISHED("FINISHED", "已办结");

    private final String code;
    private final String info;

    ProcOrderStatusEnum(String code, String info) {
        this.code = code;
        this.info = info;
    }

    public String getCode() {
        return code;
    }

    public String getInfo() {
        return info;
    }

    public static ProcOrderStatusEnum getByCode(String code) {
        for (ProcOrderStatusEnum status : values()) {
            if (status.code.equals(code)) {
                return status;
            }
        }
        return null;
    }

    /**
     * 判断是否为终态（不可被聚合覆盖）
     */
    public boolean isTerminal() {
        return this == ANSWERED || this == REVOKED || this == FINISHED;
    }


    /**
     * 判断是否为终态（不可被聚合覆盖）
     */
    public boolean isArchived() {
        return this == FINISHED;
    }
}
