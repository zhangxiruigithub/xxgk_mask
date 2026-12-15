package com.samr.xxgk.domain.vo;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.samr.common.utils.bean.BeanUtils;
import com.samr.xxgk.domain.XxgkApply;
import lombok.Data;

/**
 * 政府信息公开申请受理单 前台展示 VO
 * 已剔除敏感明文（身份证号、联系方式、证件照片等）及 *Sm 国密加密字段，
 * 仅保留业务字段与对应的 *Mask 脱敏字段。
 *
 * @author samr
 */
@Data
public class XxgkApplyVo
{
    // ===== 主键与单号字段 =====
    private Long id;
    private String applyNo;
    private Integer applyYear;
    private Integer applySeq;

    // ===== 申请人类型字段 =====
    private String applicantType;
    private String applicantUid;

    // ===== 自然人申请信息（仅保留姓名、证件类型，剔除证件号与证件照）=====
    private String natureName;
    private String natureIdcardType;
    private String natureOrgName;

    // ===== 法人/其他组织申请信息（仅保留名称、类型，剔除统一社会信用代码、法人、执照照片）=====
    private String entName;
    private String entType;

    // ===== 通用联系方式（仅保留邮编、传真，明文电话/邮件/地址已剔除）=====
    private String contactZip;
    private String contactFax;

    // ===== 申请信息 =====
    private String applySource;
    private String applyContent;
    private String applyUsage;
    private String applyPurpose;
    private String applyInfoFormat;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date applyAt;

    private Integer hasAttachment;

    // ===== 登记/收件信息 =====
    private Integer receiveFlag;
    private String receiveUser;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date receiveAt;

    // ===== 受理信息 =====
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date acceptAt;

    // ===== 补正通知 =====
    private Integer hasSupp;
    private String suppStatus;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date suppNoticeAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date suppNotifyAt;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date suppSubmitDeadline;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date suppUploadAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date suppReceiveAt;

    // ===== 咨询/延期记录 =====
    private Integer hasConsult;
    private Integer hasExtend;

    // ===== 关联标记 =====
    private Integer hasPayment;
    private Integer hasProcOrder;
    private Integer hasReview;
    private Integer hasLitigation;

    // ===== 预留与审计字段 =====
    private String oaTaskId;
    private String lstRemark;
    private String bizColumn1;
    private String bizColumn2;
    private String bizColumn3;
    private String bizColumn4;
    private String bizColumn5;

    // ===== 脱敏字段（明文与 *Sm 加密字段已剔除）=====
    private String idCardNoMask;
    private String contactPhoneMask;
    private String mailAddressMask;

    // ===== 审计字段（继承自 BaseEntity）=====
    private String createBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    private String updateBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;

    private String remark;

    // ===== 逻辑删除 =====
    private Integer deleted;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date deletedAt;

    /**
     * 从 Domain 对象转换为前台安全 VO
     *
     * @param apply 申请受理单 Domain
     * @return 前台展示 VO；若 apply 为 null 则返回 null
     */
    public static XxgkApplyVo fromDomain(XxgkApply apply)
    {
        if (apply == null)
        {
            return null;
        }
        XxgkApplyVo vo = new XxgkApplyVo();
        BeanUtils.copyBeanProp(vo, apply);
        return vo;
    }
}
