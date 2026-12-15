package com.samr.xxgk.enums;

/**
 * 申请单主状态枚举
 * 对应数据字典 dict_type = apply_status
 * code 值与 sys_dict_data.dict_value 完全一致
 */
public enum ApplyStatusEnum {

    DRAFT("DRAFT", "草稿"),
    INPUT("INPUT", "录入中"),
    SUBMITTED("SUBMITTED", "已提交"),
    NEED_MODIFY("NEED_MODIFY", "需用户修改"),
    ACCEPTED("ACCEPTED", "已受理"),
    TRANSFERRED("TRANSFERRED", "已分拨司局"),
    PROCESSING("PROCESSING", "办理中"),
    ANSWERED("ANSWERED", "已答复"),
    REVOKED("REVOKED", "已撤销"),
    FINISHED("FINISHED", "已办结"),
    /** 人工维护兜底态：正常业务不产生（CLOSE_APPLICATION 事件暂不注册），仅人工调整使用 */
    CLOSED("CLOSED", "已关闭");

    private final String code;
    private final String info;

    ApplyStatusEnum(String code, String info) {
        this.code = code;
        this.info = info;
    }

    public String getCode() {
        return code;
    }

    public String getInfo() {
        return info;
    }

    public static ApplyStatusEnum getByCode(String code) {
        for (ApplyStatusEnum status : values()) {
            if (status.code.equals(code)) {
                return status;
            }
        }
        return null;
    }

    /**
     * 判断是否为终态（不可被聚合覆盖）
     * CLOSED 为人工维护兜底态，代码保留；FINISHED 为内网最终态（全部办理单办结归档）
     */
    public boolean isTerminal() {
        return this == ANSWERED || this == REVOKED || this == CLOSED || this == FINISHED;
    }
}
