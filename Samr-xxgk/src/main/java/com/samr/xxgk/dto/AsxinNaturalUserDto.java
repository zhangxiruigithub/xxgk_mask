package com.samr.xxgk.dto;

import lombok.Data;

/**
 * 亚信统一认证平台 - 自然人信息
 * 对应SDK接口：AuthResult.getNaturalUser()
 *
 * @author samr
 */
@Data
public class    AsxinNaturalUserDto
{
    /** 证件类型（CF007） */
    private String certType;

    /** 用户状态 */
    private String userStatus;

    /** 证件编号 散列值 */
    private String certNo;

    /** 证件散列码（SM3加密后的散列值，作为唯一标识） */
    private String certKey;

    /**  用途未知 */
    private String trustKey;

    /** 证件有效日期（YYYYMMDD） */
    private String certEffDate;

    /** 证件失效日期（YYYYMMDD） */
    private String certExpDate;

    /** 注册时间（YYYYMMDD） */
    private String createTime;

    /** 用户ID */
    private String userId;

    /** 登录号码 */
    private String loginNo;

    /** 用户名称 */
    private String userName;

    /** 用户手机号 加密*/
    private String userMobile;

    /** 用户实名等级（CA002：RC03 等） */
    private String userRealLvl;

    /** 用户邮箱  */
    private String userEmail;

/* 下列值只存在于SDK中 */
    /** 用户生日（YYYYMMDD） */
    private String userBirthday;

    /** 用户性别（CA010） */
    private String userSex;

    /** 用户学历 */
    private String userEdu;

    /** 用户支付宝 */
    private String userAlipay;

    /** 用户微信 */
    private String userWeixin;

    /** 用户户籍地址 */
    private String userHomeAddress;

    /** 用户居住地址 */
    private String userLifeAddress;

    /** 用户工作单位 */
    private String userWork;

    /** 联系地址（NaturalUser.address，SDK 用户基本信息里的联系地址） */
    private String address;

    // ===== 原始 SM4 密文字段（updated by zhangxl on 20261028 存亚信 SDK 返回的原始密文，用于写入 xxgk_user 的 _SM 列）=====
    /** 证件编号原始 SM4 密文（user.getCertNo() 未解密前的值） */
    private String certNoCipher;

    /** 用户手机号原始 SM4 密文（user.getUserMobile() 未解密前的值） */
    private String userMobileCipher;

    /** 社保卡号 */
    private String userSsiNo;

    /** 发卡地 */
    private String userSsiLocation;

}
