package com.samr.xxgk.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.samr.common.core.domain.BaseEntity;
import com.samr.common.annotation.Excel;
import lombok.Data;

/**
 * 政府信息公开申请受理单对象 xxgk_apply
 * 
 * @author samr
 * @date 2023-10-27
 */
@Data
public class XxgkApply extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 自增主键 */
    private Long id;

    /** 申请受理单号，全局唯一 */
    @Excel(name = "申请受理单号")
    private String applyNo;

    /** ★ 用户年月编号（姓名首字母+年月+2位序号，如 WH20260101） */
    @Excel(name = "用户年月编号")
    private String userApplyNo;

    /** 申请年份 */
    @Excel(name = "申请年份")
    private Integer applyYear;

    /** 申请年流水号 */
    @Excel(name = "申请年流水号")
    private Integer applySeq;

    /** 申请人类型：NATURAL-公民 CORP-法人 */
    // updated by zhangxl on 20261030 用户类型旧值 NATURE/ENT 统一为 NATURAL/CORP（裁决③）
    @Excel(name = "申请人类型", readConverterExp = "NATURAL=公民,CORP=法人")
    private String applicantType;

    /** 申请人系统内UID */
    private String applicantUid;

    /** 自然人姓名（年报统计用） */
    @Excel(name = "自然人姓名")
    private String natureName;

    /** 证件类型 */
    @Excel(name = "证件类型")
    private String natureIdcardType;

    /** 20261128 敏感字段改造：明文列已停用，仅承接前端入参，落库走 idCardNoSm 加密列 */
    @Excel(name = "证件号码")
    private String natureIdcardNo;

    /** 证件正面照存储ID */
    private String natureIdcardFront;

    /** 证件背面照存储ID */
    private String natureIdcardBack;

    /** 工作单位 */
    @Excel(name = "工作单位")
    private String natureOrgName;

    /** 法人/其他组织名称（年报统计用） */
    @Excel(name = "法人/其他组织名称")
    private String entName;

    /** 企业类型：商业企业/科研机构/社会公益组织/法律服务机构/其他组织（字典 ent_type） */
    @Excel(name = "企业类型")
    private String entType;

    /** 统一社会信用代码 */
    @Excel(name = "统一社会信用代码")
    private String entCreditCode;

    /** 法定代表人姓名 */
    @Excel(name = "法定代表人姓名")
    private String entLegalPerson;

    /** 联系人姓名 */
    @Excel(name = "联系人姓名")
    private String entContactName;

    /** 营业执照照片存储ID */
    private String entLicensePhoto;

    /** 20261128 敏感字段改造：明文列已停用，仅承接前端入参，落库走 contactPhoneSm 加密列 */
    @Excel(name = "联系电话")
    private String contactPhone;

    /** 20261128 敏感字段改造：明文列已停用，仅承接前端入参，落库走 emailSm 加密列 */
    @Excel(name = "电子邮箱")
    private String contactEmail;

    /** 20261128 敏感字段改造：明文列已停用，仅承接前端入参，落库走 mailAddressSm 加密列 */
    @Excel(name = "通讯地址")
    private String contactAddress;

    /** 邮政编码 */
    @Excel(name = "邮政编码")
    private String contactZip;

    /** 传真号码 */
    @Excel(name = "传真号码")
    private String contactFax;

    /** 申请来源：WEBSITE-政府网站 MAIL-信函 IN_PERSON-当面 FAX-传真 OTHER-其他 */
    @Excel(name = "申请来源", readConverterExp = "WEBSITE=政府网站,MAIL=信函,IN_PERSON=当面,FAX=传真,OTHER=其他")
    private String applySource;

    /** 申请内容（所需政府信息的描述） */
    @Excel(name = "申请内容")
    private String applyContent;

    /** 申请用途：生产需要/生活需要/科研需要/自身信息 */
    @Excel(name = "申请用途")
    private String applyUsage;

    /** 申请用途详细说明 */
    @Excel(name = "申请用途详细说明")
    private String applyPurpose;

    /** 答复获取方式：MAIL-邮寄 SELF_PICKUP-自行领取 ONLINE_REPLY-在线系统答复 */
    @Excel(name = "答复获取方式", readConverterExp = "MAIL=邮寄,SELF_PICKUP=自行领取,ONLINE_REPLY=在线系统答复")
    private String applyInfoFormat;

    /** 申请提交时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "申请提交时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date applyAt;

    /** 是否有申请材料附件：0-否 1-是 */
    @Excel(name = "是否有申请材料附件", readConverterExp = "0=否,1=是")
    private Integer hasAttachment;

    /** 是否已登记收件：0-否 1-是 */
    @Excel(name = "是否已登记收件", readConverterExp = "0=否,1=是")
    private Integer receiveFlag;

    /** 收件登记人 */
    @Excel(name = "收件登记人")
    private String receiveUser;

    /** 收件登记时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "收件登记时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date receiveAt;

    /** 受理日（形式审查通过时按规则计算，yyyy-MM-dd 不带时分秒） */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "受理日期", width = 30, dateFormat = "yyyy-MM-dd")
    private Date acceptAt;

    /** 受理截止日（受理日后20个工作日，如有延期则根据办理单回写；yyyy-MM-dd 不带时分秒） */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "受理截止日期", width = 30, dateFormat = "yyyy-MM-dd")
    private Date deadlineAt;

    /** 申请整体状态：SUBMITTED-已提交 ACCEPTED-已受理 PROCESSING-办理中 FINISHED-已办结 CLOSED-已关闭 */
    @Excel(name = "申请整体状态", readConverterExp = "SUBMITTED=已提交,ACCEPTED=已受理,PROCESSING=办理中,FINISHED=已办结,CLOSED=已关闭")
    private String applyStatus;

    /** 形式审查驳回备注 */
    private String formViewRemark;

    /** 是否有补正：0-否 1-是 */
    @Excel(name = "是否有补正", readConverterExp = "0=否,1=是")
    private Integer hasSupp;

    /** 补正状态：PENDING-待补正 SUPPLEMENTED-已补正 OVERDUE-已逾期 */
    @Excel(name = "补正状态", readConverterExp = "PENDING=待补正,SUPPLEMENTED=已补正,OVERDUE=已逾期")
    private String suppStatus;

    /** 补正通知生效时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "补正通知生效时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date suppNoticeAt;

    /** 管理员「已通知申请人」操作时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "已通知申请人时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date suppNotifyAt;

    /** 补正材料提交截止日 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "补正材料提交截止日", width = 30, dateFormat = "yyyy-MM-dd")
    private Date suppSubmitDeadline;

    /** 申请人上传补正材料时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "申请人上传补正材料时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date suppUploadAt;

    /** 管理员「收到材料」确认时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "收到材料确认时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date suppReceiveAt;

    /** 是否有征询：0-否 1-是 */
    @Excel(name = "是否有征询", readConverterExp = "0=否,1=是")
    private Integer hasConsult;

    /** 是否有延期：0-否 1-是 */
    @Excel(name = "是否有延期", readConverterExp = "0=否,1=是")
    private Integer hasExtend;

    /** 征询子状态：CONSULTING-征询中 CONSULT_REPLIED-收到答复 CONSULT_OVERDUE-征询逾期（字典 consult_status） */
    private String consultStatus;

    /** 撤销子状态：NEGO_REVOKE-协商撤销中 REVOKED-已撤销（字典 revoke_status） */
    private String revokedStatus;

    /** 邮寄时的信函编号 */
    @Excel(name = "信函编号")
    private String mailNo;

    /** 关闭原因：DUPLICATE-重复申请 REPORT-举报异常 NOT_ACCEPT-不予受理 APPLICANT_GIVE_UP-申请人放弃 OTHER-其他 */
    @Excel(name = "关闭原因", readConverterExp = "DUPLICATE=重复申请,REPORT=举报异常,NOT_ACCEPT=不予受理,APPLICANT_GIVE_UP=申请人放弃,OTHER=其他")
    private String closeReason;

    /** 关闭时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "关闭时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date closeAt;

    /** 关闭操作人 */
    @Excel(name = "关闭操作人")
    private String closeBy;

    /** 是否有缴费记录：0-否 1-是 */
    @Excel(name = "是否有缴费记录", readConverterExp = "0=否,1=是")
    private Integer hasPayment;

    /** 是否已生成办理单：0-否 1-是 */
    @Excel(name = "是否已生成办理单", readConverterExp = "0=否,1=是")
    private Integer hasProcOrder;

    /** 是否有复议记录：0-否 1-是 */
    @Excel(name = "是否有复议记录", readConverterExp = "0=否,1=是")
    private Integer hasReview;

    /** 是否有诉讼记录：0-否 1-是 */
    @Excel(name = "是否有诉讼记录", readConverterExp = "0=否,1=是")
    private Integer hasLitigation;

    /** OA工单号，二期接口对接后回填 */
    @Excel(name = "OA工单号")
    private String oaTaskId;

    /** 预留业务字段1 */
    private String bizColumn1;

    /** 预留业务字段2 */
    private String bizColumn2;

    /** 预留业务字段3 */
    private String bizColumn3;

    /** 预留业务字段4 */
    private String bizColumn4;

    /** 预留业务字段5 */
    private String bizColumn5;

    /** 证件号码（明文，加密存储） */
    private String idCardNoSm;

    /** 证件号码（脱敏显示，如：110***********1234） */
    private String idCardNoMask;

    /** 联系电话（明文，加密存储） */
    private String contactPhoneSm;

    /** 联系电话（脱敏显示，如：138****5678） */
    private String contactPhoneMask;

    /** 通信地址（明文，加密存储） */
    private String mailAddressSm;

    /** 通信地址（脱敏显示，如：北京市***区***路**号） */
    private String mailAddressMask;

    /** 邮箱地址（明文，加密存储） */
    private String emailSm;

    /** 邮箱地址（脱敏显示，如：z169*.com */
    private String emailMask;

    /** 逻辑删除：0-未删 1-已删 */
    private Integer deletedFlg;

    /** 删除时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date deletedAt;
}