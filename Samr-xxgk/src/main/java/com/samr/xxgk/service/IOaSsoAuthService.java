package com.samr.xxgk.service;

import com.samr.xxgk.dto.OaSsoTokenDto;
import com.samr.xxgk.dto.OaTokenInfoDto;
import com.samr.xxgk.dto.OaUserInfoDto;

public interface IOaSsoAuthService
{
    /**
     * 通过授权码获取Token
     *
     * @param code 授权码
     * @return Token对象，失败返回null
     */
    OaSsoTokenDto getTokenByCode(String code);
    
    /**
     * 通过授权码认证并获取用户信息
     * 注意：此方法会内部调用 exchangeTokenByCode 换 token，code 只能用一次
     *
     * @param code 授权码
     * @return 用户信息，失败返回null
     */
    OaUserInfoDto authenticateByCode(String code);

    /**
     * 通过已有的 access_token + uid 获取用户信息
     * v0.1 规范：getUserInfo 必须传三个参数 client_id + access_token + uid
     * 这是推荐方式，避免重复换 token
     *
     * @param accessToken access_token（来自 getToken 返回值）
     * @param uid         用户唯一标识（来自 getToken 返回值）
     * @return 用户信息，失败返回null
     */
    OaUserInfoDto getUserInfo(String accessToken, String uid);
    
    /**
     * 刷新AccessToken
     *
     * @param refreshToken 刷新令牌
     * @return 新的OaSsoTokenDto对象，失败返回null
     */
    OaSsoTokenDto refreshAccessToken(String refreshToken);
    
    /**
     * 注销Token
     *
     * @param accessToken 需要注销的access_token
     * @return 是否注销成功
     */
    boolean revokeToken(String accessToken);
    
    /**
     * 检查Token是否有效
     *
     * @param accessToken 需要检查的access_token
     * @return Token是否有效
     */
    boolean checkTokenValid(String accessToken);
    
    /**
     * 获取Token详细信息
     *
     * @param accessToken 需要查询的access_token
     * @return Token详细信息，失败返回null
     */
    OaTokenInfoDto getTokenInfo(String accessToken);
}
