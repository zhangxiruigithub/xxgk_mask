package com.samr.xxgk.domain.vo;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.samr.common.utils.bean.BeanUtils;
import com.samr.xxgk.domain.XxgkUser;
import lombok.Data;

/**
 * 信息公开申请用户 前台展示 VO
 * 已剔除敏感明文（身份证号、手机号、邮箱、地址、证件照片、支付宝/微信/社保卡等）
 * 及 *Sm 国密加密字段、亚信认证密钥字段，仅保留业务字段与对应的 *Mask 脱敏字段。
 *
 * @author samr
 */
@Data
public class XxgkUserVo
{
    // ===== 主键与身份标识字段（剔除 authUserKey）=====
    private Long userId;
    private String authUserId;
    private Integer userType;

    // ===== 自然人身份信息（剔除证件号、证件照片、支付宝、微信、家庭/生活地址、社保卡号）=====
    private String natureName;
    private String idCardType;
    private String certEffDate;
    private String certExpDate;
    private String userRealLvl;
    private String userBirthday;
    private String userSex;
    private String userEdu;
    private String userWork;
    private String userSsiLocation;

    // ===== 法人/组织身份信息（剔除法人证件号、法人手机号、法人证件路径）=====
    private String entName;
    private String creditCode;
    private String entType;
    private String legalPerson;
    private String legalCertType;
    private String legalCertBeginDate;
    private String legalCertEndDate;
    private String corpStatus;

    // ===== 通用联系与业务补充字段（仅保留联系人、传真、邮编，明文电话/邮箱/地址已剔除）=====
    private String contactPerson;
    private String fax;
    private String postalCode;

    // ===== 脱敏字段（明文与 *Sm 加密字段已剔除）=====
    private String phoneMask;
    private String emailMask;
    private String idCardNumberMask;
    private String addressMask;
    private String legalCertNoMask;

    // ===== 同步与审计字段 =====
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date syncTime;

    private String createBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    private String updateBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;

    private String remark;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date deletedAt;
    private Integer deletedFlg;

    /**
     * 从 Domain 对象转换为前台安全 VO
     *
     * @param user 用户同步 Domain
     * @return 前台展示 VO；若 user 为 null 则返回 null
     */
    public static XxgkUserVo fromDomain(XxgkUser user)
    {
        if (user == null)
        {
            return null;
        }
        XxgkUserVo vo = new XxgkUserVo();
        BeanUtils.copyBeanProp(vo, user);
        return vo;
    }
}
