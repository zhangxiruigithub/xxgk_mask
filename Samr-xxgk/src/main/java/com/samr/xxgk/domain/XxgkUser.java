package com.samr.xxgk.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.samr.common.core.domain.BaseEntity;
import lombok.Data;

/**
 * 信息公开申请用户同步表 xxgk_user
 * 存储亚信统一认证平台同步的自然人、法人实名信息
 *
 * @author samr
 */
@Data
public class XxgkUser extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    // ===== 主键与身份标识字段 =====
    private Long userId;
    private String authUserId;
    private String authUserKey;
    private String userType;

    // ===== 自然人身份信息 =====
    private String natureName;
    private String idCardType;
    /** 20261128 敏感字段改造：明文列已停用，仅承接前端入参，落库走 idCardNumberSm 加密列 */
    private String idCardNumber;
    private String certEffDate;
    private String certExpDate;
    private String userRealLvl;
    private String userBirthday;
    private String userSex;
    private String userEdu;
    private String userAlipay;
    private String userWeixin;
    private String userHomeAddress;
    private String userLifeAddress;
    private String userWork;
    private String userSsiNo;
    private String userSsiLocation;
    private String idCardPhotoFront;
    private String idCardPhotoBack;

    // ===== 法人/组织身份信息 =====
    private String entName;
    private String creditCode;
    private String entType;
    private String legalPerson;
    private String legalCertType;
    /** 20261128 敏感字段改造：明文列已停用，仅承接前端入参，落库走 legalCertNoSm 加密列 */
    private String legalCertNo;
    /** 20261128 敏感字段改造：明文列已停用，仅承接前端入参，落库走 legalMobileSm 加密列 */
    private String legalMobile;
    private String legalCertBeginDate;
    private String legalCertEndDate;
    private String corpStatus;
    private String legalCertPath;

    // ===== 通用联系与业务补充字段 =====
    private String contactPerson;
    /** 20261128 敏感字段改造：明文列已停用，仅承接前端入参，落库走 phoneSm 加密列 */
    private String phone;
    private String fax;
    /** 20261128 敏感字段改造：明文列已停用，仅承接前端入参，落库走 addressSm 加密列 */
    private String address;
    private String postalCode;
    /** 20261128 敏感字段改造：明文列已停用，仅承接前端入参，落库走 emailSm 加密列 */
    private String email;

    // ===== 脱敏与加密字段 =====
    private String phoneMask;
    private String phoneSm;
    private String emailMask;
    private String emailSm;
    private String idCardNumberMask;
    private String idCardNumberSm;
    private String addressMask;
    private String addressSm;
    private String legalCertNoMask;
    private String legalCertNoSm;
    // 20261128 敏感字段改造：法人手机号 mask 展示 + sm 密文存储
    private String legalMobileMask;
    private String legalMobileSm;

    // ===== 同步与审计字段 =====
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date syncTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date deletedAt;
    private Integer deletedFlg;

}