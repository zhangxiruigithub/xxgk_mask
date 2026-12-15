package com.samr.xxgk.enums;

public enum AuditTypeEnum
{
    FORM_REVIEW_PASS("FORM_REVIEW_PASS", "形式审查通过", "形式审查通过", "1", "ALL"),
    FORM_REVIEW_REJECT("FORM_REVIEW_REJECT", "形式审查驳回", "形式审查驳回，原因：%s", "1", "ALL"),
    BIND_OA_INFO("BIND_OA_INFO", "关联OA信息", "已关联OA，文书号：%s", "1", "ADMIN"),
    UPLOAD_DELAY_DOC("UPLOAD_DELAY_DOC", "上传延时文书", "上传延期文书，延期%s天", "1", "ALL"),
    UPLOAD_CONSULT_DOC("UPLOAD_CONSULT_DOC", "上传征询文书", "上传征询文书", "1", "ALL"),
    UPLOAD_SUPPLY_DOC("UPLOAD_SUPPLY_DOC", "上传补正文书", "上传补正文书", "1", "ALL"),
    UPLOAD_SUPPLY_MATERIAL("UPLOAD_SUPPLY_MATERIAL", "上传补正资料", "上传补正资料", "1", "ALL"),
    MANUAL_INTERVENE("MANUAL_INTERVENE", "人工干预", "人工干预，调整优先级", "1", "ADMIN"),
    REVOKE_USER_INITIATIVE("REVOKE_USER_INITIATIVE", "申请人主动撤销", "申请人主动撤销", "1", "ALL"),
    REVOKE_NEGOTIATE_CONFIRM("REVOKE_NEGOTIATE_CONFIRM", "协商撤销确认", "协商撤销确认", "1", "ALL"),
    SYSTEM_STATUS_CHANGE("SYSTEM_STATUS_CHANGE", "系统状态变更", "系统自动流转状态", "0", "ADMIN"),
    DATA_SYNC("DATA_SYNC", "数据同步", "数据同步操作", "0", "ADMIN");

    private final String code;
    private final String desc;
    private final String summaryTemplate;
    private final String displayFlg;
    private final String visibilityScope;

    AuditTypeEnum(String code, String desc, String summaryTemplate, String displayFlg, String visibilityScope)
    {
        this.code = code;
        this.desc = desc;
        this.summaryTemplate = summaryTemplate;
        this.displayFlg = displayFlg;
        this.visibilityScope = visibilityScope;
    }

    public String getCode()
    {
        return code;
    }

    public String getDesc()
    {
        return desc;
    }

    public String getSummaryTemplate()
    {
        return summaryTemplate;
    }

    public String getDisplayFlg()
    {
        return displayFlg;
    }

    public String getVisibilityScope()
    {
        return visibilityScope;
    }

    public static AuditTypeEnum getByCode(String code)
    {
        for (AuditTypeEnum type : values())
        {
            if (type.code.equals(code))
            {
                return type;
            }
        }
        return null;
    }
}
