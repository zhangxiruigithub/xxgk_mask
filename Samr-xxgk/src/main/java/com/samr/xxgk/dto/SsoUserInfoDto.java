
package com.samr.xxgk.dto;

import com.samr.xxgk.enums.ApplicantTypeEnum;
import lombok.Data;

/**
 * 亚信统一认证平台 - 用户信息聚合DTO
 * 封装ticket换取token后获取的自然人/法人信息
 *
 * @author samr
 */
@Data
public class SsoUserInfoDto
{
    /** 用户类型：NATURAL-自然人，CORP-法人 */
    private String userType;

    /** 令牌识别码（ticket换取的tokenSNO） */
    private String tokenSno;

    /** 统一用户唯一标识（自然人取certKey，法人取certificateKey） */
    private String ssoUserId;

    /** 自然人信息 */
    private AsxinNaturalUserDto naturalUser;

    /** 法人信息 */
    private AsxinCorpUserDto corpUser;

    /**
     * 获取邮箱
     */
    public String getEmail()
    {
        if (ApplicantTypeEnum.NATURAL.getCode().equals(userType) && naturalUser != null)
        {
            return naturalUser.getUserEmail();
        }
        return null;
    }
}
