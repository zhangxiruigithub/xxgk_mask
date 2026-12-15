package com.samr.xxgk.dto;

import lombok.Data;

import java.util.Date;

/**
 * 亚信统一认证平台 - 法人信息
 * 对应SDK接口：AuthResult.getCorpUser()
 *
 * @author samr
 */
@Data
public class AsxinCorpUserDto
{
    /** 用户ID 没用到*/
    private Long corpId;

    /** 法人类型（CA005） C01-C04 */
    private String corpType;

    /** 有效期起始日期（YYYYMMDD） */
    private String legalCertnoBeginDate;

    /** 有效期到期日期（YYYYMMDD） */
    private String legalCertnoEndDate;

    /** 法人名称 */
    private String corpName;

    /** 法人机构代码（社会信用代码/工商注册号） */
    private String certificateSno;

    /** 法人机构代码散列值（SM3(法人机构代码)，作为唯一标识） */
    private String certificateKey;

    /** 法定代表人姓名 */
    private String legalName;

    /** 法定代表人证件号码 */
    private String legalCertno;

    /** 法定代表人证件类型（CF007） */
    private String legalCertType;

    /** 法定代表人手机号 */
    private String legalMobile;

    /** 注册日期*/
    private Date dataStamp;

    /** 法定代表人证件号码散列值 */
    private String legalCertKey;

    /** 法人状态（CA006） */
    private String corpStatus;

    /** 企业地址（Corporator.address，SDK 法人信息里的注册地址） */
    private String address;

    // ===== 原始 SM4 密文字段（updated by zhangxl on 20261028 存亚信 SDK 返回的原始密文，用于写入 xxgk_user 的 _SM 列）=====
    /** 法定代表人手机号原始 SM4 密文（corp.getLegalMobile() 未解密前的值） */
    private String legalMobileCipher;

    /** 法定代表人证件号码原始 SM4 密文（corp.getLegalCertNo() 未解密前的值） */
    private String legalCertnoCipher;
}
