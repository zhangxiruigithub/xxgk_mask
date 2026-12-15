
package com.samr.xxgk.service;

import com.samr.xxgk.dto.SsoUserInfoDto;

/**
 * 亚信统一认证平台服务接口
 * 认证流程：ticket → token → 获取自然人/法人信息
 *
 * @author samr
 */
public interface ISsoAuthService
{
    /**
     * 检查亚信服务健康状态
     * 对应SDK：AuthResult getHeart()
     *
     * @return 服务是否正常
     */
    boolean checkServiceHealth();

    /**
     * 获取亚信登录/信任传递地址
     * 对应SDK：String getUrls(AuthRequest request)
     *
     * @param keyType 类型标识：
     *                ACL102 - 自然人登录
     *                ACL202 - 法人登录
     *                ACL106 - 自然人信任传递
     *                ACL206 - 法人信任传递
     * @return 登录/信任传递地址
     */
    String getUrls(String keyType);

    /**
     * 根据票据认证并获取用户信息
     * 流程：用ticket换取tokenSNO，再用tokenSNO获取自然人或法人信息
     *
     * @param ticket 亚信统一认证平台票据
     * @return 用户信息（包含自然人或法人数据）
     */
    SsoUserInfoDto authenticateByTicket(String ticket);

    /**
     * 根据tokenSNO获取自然人用户资料
     * 对应SDK：AuthResult getNaturalUser(AuthRequest request)
     *
     * @param tokenSNO 令牌识别码
     * @return 自然人信息
     */
    SsoUserInfoDto getNaturalUser(String tokenSNO);

    /**
     * 根据tokenSNO获取法人用户资料
     * 对应SDK：AuthResult getCorpUser(AuthRequest request)
     *
     * @param tokenSNO 令牌识别码
     * @return 法人信息
     */
    SsoUserInfoDto getCorpUser(String tokenSNO);
}
