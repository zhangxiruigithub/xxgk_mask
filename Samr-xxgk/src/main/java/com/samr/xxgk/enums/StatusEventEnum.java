package com.samr.xxgk.enums;

/**
 * 状态事件枚举
 * 各事件码对应前端操作按钮/对话框触发的状态变更，另含部分非UI触发的系统事件（如外网用户提交、生成PDF传OA等）
 * 注：原 xxgk_oper_display 操作字典已删除，事件码以本枚举为唯一权威来源
 */
public enum StatusEventEnum {

    // ===== 外网用户操作事件 =====
    SUBMIT_APPLICATION("SUBMIT_APPLICATION", "提交申请"),
    UPLOAD_SUPPLEMENT_MATERIAL("UPLOAD_SUPPLEMENT_MATERIAL", "上传补正材料"),
    WITHDRAW_APPLICATION("WITHDRAW_APPLICATION", "撤回到草稿（形式审查前）"),

    // ===== 内网办件员操作事件 =====
    // RECEIVE 保留无引用：收件登记由 SubmitApplicationRule 提交兜底承载
    RECEIVE("RECEIVE", "收件"),
    FORMAL_REVIEW_PASS("FORMAL_REVIEW_PASS", "形式审查通过"),
    FORMAL_REVIEW_REJECT("FORMAL_REVIEW_REJECT", "形式审查驳回"),
    TRANSFER_OA("TRANSFER_OA", "分拨OA"),
    GENERATE_UPLOAD_PDF("GENERATE_UPLOAD_PDF", "生成PDF并上传OA"),
    UPLOAD_SUPPLEMENT_DOC("UPLOAD_SUPPLEMENT_DOC", "上传补正通知书"),
    UPLOAD_CONSULT_DOC("UPLOAD_CONSULT_DOC", "发出征询函"),
    UPLOAD_DELAY_DOC("UPLOAD_DELAY_DOC", "延期通知"),
    UPLOAD_REPLY_DOC("UPLOAD_REPLY_DOC", "上传答复书"),
    FINISH_ARCHIVE("FINISH_ARCHIVE", "办结归档"),
    CONTACT_REVOKE("CONTACT_REVOKE", "联系撤销"),
    CONFIRM_REVOKE("CONFIRM_REVOKE", "确认撤销"),
    CLOSE_APPLICATION("CLOSE_APPLICATION", "关闭申请"),

    // ===== 人工干预类事件 =====
    MANUAL_ADJUST("MANUAL_ADJUST", "人工干预");

    private final String code;
    private final String info;

    StatusEventEnum(String code, String info) {
        this.code = code;
        this.info = info;
    }

    public String getCode() {
        return code;
    }

    public String getInfo() {
        return info;
    }

    public static StatusEventEnum getByCode(String code) {
        for (StatusEventEnum event : values()) {
            if (event.code.equals(code)) {
                return event;
            }
        }
        return null;
    }
}
