package com.samr.xxgk.service.impl;

import com.alibaba.fastjson2.JSONObject;
import com.samr.xxgk.config.OaSsoConfig;
import com.samr.xxgk.dto.OaSsoTokenDto;
import com.samr.xxgk.dto.OaTokenInfoDto;
import com.samr.xxgk.dto.OaUserInfoDto;
import com.samr.xxgk.service.IOaSsoAuthService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

@Service
public class OaSsoAuthServiceImpl implements IOaSsoAuthService
{
    private static final Logger log = LoggerFactory.getLogger(OaSsoAuthServiceImpl.class);

    @Autowired
    private RestTemplate restTemplate;

    @Autowired
    private OaSsoConfig oaSsoConfig;

    // ==================== 获取 Token ====================

    @Override
    public OaSsoTokenDto getTokenByCode(String code)
    {
        return exchangeTokenByCode(code);
    }

    /**
     * 通过授权码换取Token
     * v0.1 规范：POST 表单，参数 client_id + client_secret + code + grant_type + redirect_uri
     * 返回值包含 access_token + refresh_token + uid + expires_in
     */
    private OaSsoTokenDto exchangeTokenByCode(String code)
    {
        try
        {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

            MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
            params.add("grant_type", "authorization_code");
            params.add("code", code);
            params.add("client_id", oaSsoConfig.getClientId());
            params.add("client_secret", oaSsoConfig.getClientSecret());
            params.add("redirect_uri", oaSsoConfig.getRedirectUri());

            HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(params, headers);
            ResponseEntity<String> response = restTemplate.exchange(
                    oaSsoConfig.getTokenUrl(), HttpMethod.POST, entity, String.class);

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null)
            {
                JSONObject json = JSONObject.parseObject(response.getBody());
                OaSsoTokenDto tokenDto = new OaSsoTokenDto();
                tokenDto.setAccess_token(json.getString("access_token"));
                tokenDto.setRefresh_token(json.getString("refresh_token"));
                tokenDto.setUid(json.getString("uid"));
                tokenDto.setExpires_in(json.getLong("expires_in"));
                tokenDto.setErrcode(json.getString("errcode"));
                tokenDto.setMsg(json.getString("msg"));

                if (tokenDto.getErrcode() != null && !tokenDto.getErrcode().isEmpty())
                {
                    log.error("换取token失败，错误码：{}，错误信息：{}", tokenDto.getErrcode(), tokenDto.getMsg());
                    return null;
                }

                log.info("换取token成功，access_token长度：{}，uid：{}",
                        tokenDto.getAccess_token() != null ? tokenDto.getAccess_token().length() : 0,
                        tokenDto.getUid());
                return tokenDto;
            }
            log.error("换取token失败，响应状态：{}", response.getStatusCode());
            return null;
        }
        catch (Exception e)
        {
            log.error("调用竹云token接口异常", e);
            return null;
        }
    }

    // ==================== 获取用户信息 ====================

    /**
     * 通过授权码认证并获取用户信息
     * 注意：此方法会内部调用 exchangeTokenByCode 换 token，code 只能用一次
     * 如果调用方已经有 token，应该用 getUserInfo(accessToken, uid) 避免重复换 token
     */
    @Override
    public OaUserInfoDto authenticateByCode(String code)
    {
        OaSsoTokenDto ssoToken = exchangeTokenByCode(code);
        if (ssoToken == null || ssoToken.getAccess_token() == null)
        {
            throw new RuntimeException("获取access_token失败");
        }
        return getUserInfo(ssoToken.getAccess_token(), ssoToken.getUid());
    }

    /**
     * 通过 access_token + uid 获取用户信息（推荐方式）
     * v0.1 规范：getUserInfo 三个参数都要传 client_id + access_token + uid
     */
    @Override
    public OaUserInfoDto getUserInfo(String accessToken, String uid)
    {
        try
        {
            String url = oaSsoConfig.getUserinfoUrl()
                    + "?access_token=" + accessToken
                    + "&client_id=" + oaSsoConfig.getClientId()
                    + "&uid=" + uid;
            log.info("url-->{}", url);
            HttpHeaders headers = new HttpHeaders();
            HttpEntity<String> entity = new HttpEntity<>(headers);
            ResponseEntity<String> response = restTemplate.exchange(
                    url, HttpMethod.GET, entity, String.class);

            log.info("response.getStatusCode() -->{}", response.getStatusCode() );
            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null)
            {
                log.info("竹云getUserInfo接口响应原始内容：{}", response.getBody());
                JSONObject json = JSONObject.parseObject(response.getBody());

                // 检查错误码
                String errcode = json.getString("errcode");
                if (errcode != null && !errcode.isEmpty())
                {
                    log.error("获取用户信息失败，错误码：{}，错误信息：{}", errcode, json.getString("msg"));
                    throw new RuntimeException("获取竹云用户信息失败：" + json.getString("msg"));
                }

                OaUserInfoDto dto = new OaUserInfoDto();
                // 优先用响应体的 uid，如果没有则用传入参数兜底（exchangeToken 已经拿到 uid）
                String responseUid = json.getString("uid");
                log.info("responseUid：{}", responseUid);
//                if (responseUid != null && !responseUid.isEmpty())
//                {
//                    dto.setUid(responseUid);
//                }
//                else
//                {
                    dto.setUid(uid);
//                }
                dto.setLoginName(json.getString("loginName"));
                dto.setDisplayName(json.getString("displayName"));
                dto.setMobile(json.getString("mobile"));
                dto.setMail(json.getString("mail"));
                dto.setEmployeeNumber(json.getString("employeeNumber"));
                dto.setOrgNumber(json.getString("orgNumber"));
                dto.setOrgNamePath(json.getString("orgNamePath"));
                dto.setOrgCodePath(json.getString("orgCodePath"));
                dto.setGivenName(json.getString("givenName"));
                dto.setSpRoleList(json.getString("spRoleList"));
                dto.setTitle(json.getString("title"));
                dto.setGender(json.getString("gender"));
                dto.setBirthDay(json.getString("birthDay"));
                dto.setIdentityNumber(json.getString("identityNumber"));
                dto.setIdentityType(json.getString("identityType"));
                dto.setWechatNo(json.getString("wechatNo"));
                dto.setPinyinShortName(json.getString("pinyinShortName"));
                dto.setUpdateDate(json.getString("updateDate"));
                dto.setChangePwdAt(json.getString("changePwdAt"));
                dto.setPwdPolicy(json.getString("pwdPolicy"));
                dto.setSecAccValid(json.getInteger("secAccValid"));

                log.info("获取用户信息成功，uid：{}，loginName：{}，displayName：{}",
                        dto.getUid(), dto.getLoginName(), dto.getDisplayName());
                return dto;
            }
            log.error("获取用户信息失败，响应状态：{}", response.getStatusCode());
            throw new RuntimeException("获取竹云用户信息失败");
        }
        catch (RuntimeException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            log.error("调用竹云用户信息接口异常", e);
            throw new RuntimeException("获取用户信息异常：" + e.getMessage(), e);
        }
    }

    // ==================== 刷新 Token ====================

    /**
     * 刷新AccessToken
     * v0.1 规范：POST 表单，参数 client_id + client_secret + refresh_token + grant_type=refresh_token
     */
    @Override
    public OaSsoTokenDto refreshAccessToken(String refreshToken)
    {
        if (oaSsoConfig.getRefreshTokenUrl() == null || oaSsoConfig.getRefreshTokenUrl().isEmpty())
        {
            log.warn("未配置refreshTokenUrl，无法刷新Token");
            return null;
        }

        try
        {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

            MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
            params.add("grant_type", "refresh_token");
            params.add("refresh_token", refreshToken);
            params.add("client_id", oaSsoConfig.getClientId());
            params.add("client_secret", oaSsoConfig.getClientSecret());

            HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(params, headers);
            ResponseEntity<String> response = restTemplate.exchange(
                    oaSsoConfig.getRefreshTokenUrl(), HttpMethod.POST, entity, String.class);

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null)
            {
                JSONObject json = JSONObject.parseObject(response.getBody());
                OaSsoTokenDto tokenDto = new OaSsoTokenDto();
                tokenDto.setAccess_token(json.getString("access_token"));
                tokenDto.setRefresh_token(json.getString("refresh_token"));
                tokenDto.setUid(json.getString("uid"));
                tokenDto.setExpires_in(json.getLong("expires_in"));
                tokenDto.setErrcode(json.getString("errcode"));
                tokenDto.setMsg(json.getString("msg"));

                log.info("刷新Token成功");
                return tokenDto;
            }
            log.error("刷新Token失败，响应状态：{}", response.getStatusCode());
            return null;
        }
        catch (Exception e)
        {
            log.error("调用竹云刷新Token接口异常", e);
            return null;
        }
    }

    // ==================== 注销 Token（revoke）====================

    /**
     * 注销Token
     * v0.1 规范：GET 方法，只传 access_token
     * 返回值：成功 {"result":"true"}，失败 {"result":"false"} 或 errcode
     */
    @Override
    public boolean revokeToken(String accessToken)
    {
        if (oaSsoConfig.getRevokeTokenUrl() == null || oaSsoConfig.getRevokeTokenUrl().isEmpty())
        {
            log.warn("未配置revokeTokenUrl，无法注销Token");
            return false;
        }

        try
        {
            String url = oaSsoConfig.getRevokeTokenUrl() + "?access_token=" + accessToken;

            HttpHeaders headers = new HttpHeaders();
            HttpEntity<String> entity = new HttpEntity<>(headers);
            ResponseEntity<String> response = restTemplate.exchange(
                    url, HttpMethod.GET, entity, String.class);

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null)
            {
                JSONObject json = JSONObject.parseObject(response.getBody());
                String result = json.getString("result");
                boolean success = "true".equalsIgnoreCase(result);
                if (success)
                {
                    log.info("注销Token成功");
                }
                else
                {
                    log.warn("注销Token返回false，errcode：{}，msg：{}",
                            json.getString("errcode"), json.getString("msg"));
                }
                return success;
            }
            log.error("注销Token失败，响应状态：{}", response.getStatusCode());
            return false;
        }
        catch (Exception e)
        {
            log.error("调用竹云注销Token接口异常", e);
            return false;
        }
    }

    // ==================== 检查 Token 是否有效 ====================

    /**
     * 检查Token是否有效
     * v0.1 规范：GET checkTokenValid，只传 access_token
     * 返回值：有效 {"result":"true"}，无效 {"result":"false"}
     */
    @Override
    public boolean checkTokenValid(String accessToken)
    {
        if (oaSsoConfig.getCheckTokenValidUrl() == null || oaSsoConfig.getCheckTokenValidUrl().isEmpty())
        {
            log.warn("未配置checkTokenValidUrl，无法校验Token");
            return false;
        }

        try
        {
            String url = oaSsoConfig.getCheckTokenValidUrl() + "?access_token=" + accessToken;

            HttpHeaders headers = new HttpHeaders();
            HttpEntity<String> entity = new HttpEntity<>(headers);
            ResponseEntity<String> response = restTemplate.exchange(
                    url, HttpMethod.GET, entity, String.class);

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null)
            {
                JSONObject json = JSONObject.parseObject(response.getBody());
                String result = json.getString("result");
                return "true".equalsIgnoreCase(result);
            }
            log.warn("校验Token失败，响应状态：{}", response.getStatusCode());
            return false;
        }
        catch (Exception e)
        {
            log.error("校验Token有效性异常", e);
            return false;
        }
    }

    // ==================== 查询 Token 信息 ====================

    /**
     * 获取Token详细信息（getTokenInfo）
     * v0.1 规范：GET getTokenInfo，只传 access_token
     * 返回值：uid + createDate + expireDate（都是秒）；失败带 errcode + msg
     */
    @Override
    public OaTokenInfoDto getTokenInfo(String accessToken)
    {
        if (oaSsoConfig.getTokenInfoUrl() == null || oaSsoConfig.getTokenInfoUrl().isEmpty())
        {
            log.warn("未配置tokenInfoUrl，无法查询Token信息");
            return null;
        }

        try
        {
            String url = oaSsoConfig.getTokenInfoUrl() + "?access_token=" + accessToken;

            HttpHeaders headers = new HttpHeaders();
            HttpEntity<String> entity = new HttpEntity<>(headers);
            ResponseEntity<String> response = restTemplate.exchange(
                    url, HttpMethod.GET, entity, String.class);

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null)
            {
                JSONObject json = JSONObject.parseObject(response.getBody());

                OaTokenInfoDto tokenInfo = new OaTokenInfoDto();
                tokenInfo.setUid(json.getString("uid"));
                tokenInfo.setCreateDate(json.getLong("createDate"));
                tokenInfo.setExpireDate(json.getLong("expireDate"));
                tokenInfo.setErrcode(json.getString("errcode"));
                tokenInfo.setMsg(json.getString("msg"));

                if (tokenInfo.getErrcode() != null && !tokenInfo.getErrcode().isEmpty())
                {
                    log.warn("查询Token信息失败，错误码：{}，错误信息：{}",
                            tokenInfo.getErrcode(), tokenInfo.getMsg());
                }
                else
                {
                    log.info("查询Token信息成功，uid={}，expireDate={}",
                            tokenInfo.getUid(), tokenInfo.getExpireDate());
                }
                return tokenInfo;
            }
            log.error("查询Token信息失败，响应状态：{}", response.getStatusCode());
            return null;
        }
        catch (Exception e)
        {
            log.error("查询Token信息异常", e);
            return null;
        }
    }
}
