package com.samr.xxgk.service.impl;

import java.io.File;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import com.samr.xxgk.config.SsoAuthConfig;
import com.samr.xxgk.constant.SsoApiConstants;
import com.samr.xxgk.dto.AsxinCorpUserDto;
import com.samr.xxgk.dto.AsxinNaturalUserDto;
import com.samr.xxgk.dto.SsoUserInfoDto;
import com.samr.xxgk.exception.AuthException;
import com.samr.xxgk.service.ISsoAuthService;

import gov.zwfw.iam.auth.client.TacsAuthClient;
import gov.zwfw.iam.auth.request.AuthRequest;
import gov.zwfw.iam.auth.response.AuthResult;
import gov.zwfw.iam.auth.response.CorpAccount;
import gov.zwfw.iam.auth.response.Token;
import gov.zwfw.iam.auth.response.UcInfoUser;
import gov.zwfw.iam.client.TacsHttpClient;
import gov.zwfw.iam.comm.ClientEncryUtil;
import gov.zwfw.iam.corp.request.Corporator;
import gov.zwfw.iam.dict.client.TacsDictClient;
import gov.zwfw.iam.dict.request.UrlRequest;
import gov.zwfw.iam.dict.response.UrlResult;
import gov.zwfw.iam.heart.client.TacsHeartClient;
import gov.zwfw.iam.heart.result.HeartResult;
import gov.zwfw.iam.user.request.NaturalUser;

/**
 * 亚信统一认证平台服务实现（SDK 版）
 *
 * 使用官方 tacs-prod-sdk 替代原自实现的 SM9/SM4 签名加密逻辑。
 * SDK 内部自动完成证书加载、签名、加密、验签，本类只负责：
 * 1. SDK 初始化（TacsHttpClient.init）
 * 2. 调用 SDK Client 获取数据
 * 3. SDK DTO → 本系统 DTO 的字段映射
 *
 * @author samr
 */
@Service
public class SsoAuthServiceImpl implements ISsoAuthService
{
    private static final Logger log = LoggerFactory.getLogger(SsoAuthServiceImpl.class);

    /** SDK 是否已初始化（懒加载） */
    private static volatile boolean sdkInitialized = false;

    /** 初始化锁 */
    private static final Object INIT_LOCK = new Object();

    @Autowired
    private SsoAuthConfig ssoConfig;

    /**
     * 懒加载 SDK：第一次调用任何接口时自动初始化
     */
    private void ensureSdkInit()
    {
        if (sdkInitialized) return;
        synchronized (INIT_LOCK)
        {
            if (sdkInitialized) return;
            try
            {
                String cerPath = ssoConfig.getLicensePath();
                String cerDir;

                if (cerPath.startsWith("classpath:"))
                {
                    ClassPathResource resource = new ClassPathResource(cerPath.substring("classpath:".length()));
                    cerDir = resource.getFile().getParentFile().getAbsolutePath();
                }
                else
                {
                    File cerFile = new File(cerPath);
                    cerDir = cerFile.isDirectory() ? cerFile.getAbsolutePath() : cerFile.getParentFile().getAbsolutePath();
                }

                TacsHttpClient.init(cerDir, ssoConfig.getBaseUrl());
                sdkInitialized = true;
                log.info("SDK 初始化成功：accessId={}, baseUrl={}", TacsHttpClient.accessId, ssoConfig.getBaseUrl());
            }
            catch (Exception e)
            {
                log.error("SDK 初始化失败", e);
                throw new AuthException("SDK 初始化失败：" + e.getMessage(), e);
            }
        }
    }

    @Override
    public boolean checkServiceHealth()
    {
        try
        {
            ensureSdkInit();
            log.info("[SDK→uc-agent] 调 TacsHeartClient.getHeart...");
            long t0 = System.currentTimeMillis();
            HeartResult result = TacsHeartClient.getInstance().getHeart();
            long cost = System.currentTimeMillis() - t0;
            boolean healthy = SsoApiConstants.CODE_AUTH_SUCCESS.equals(result.getCode());
            log.info("[SDK→uc-agent] getHeart 返回 (耗时{}ms): code={}, msg={}, healthy={}", cost, result.getCode(), result.getMsg(), healthy);
            return healthy;
        }
        catch (Exception e)
        {
            log.error("[SDK→uc-agent] getHeart 异常", e);
            return false;
        }
    }

    @Override
    public String getUrls(String keyType)
    {
        try
        {
            ensureSdkInit();
            UrlRequest req = new UrlRequest();
            req.setKeyType(keyType);

            log.info("[SDK→uc-agent] 调 TacsDictClient.getUrls, keyType={}", keyType);
            long t0 = System.currentTimeMillis();
            UrlResult result = TacsDictClient.getInstance().getUrls(req);
            long cost = System.currentTimeMillis() - t0;

            // 打印 SDK 原始返回的所有字段，方便排查
            log.info("[SDK→uc-agent] getUrls 返回 (耗时{}ms): code={}, msg={}, urlAddress={}, urls.size={}",
                    cost, result.getCode(), result.getMsg(), result.getUrlAddress(),
                    result.getUrls() == null ? "null" : result.getUrls().size());
            if (result.getUrls() != null)
            {
                for (gov.zwfw.iam.dict.response.UrlInfo info : result.getUrls())
                {
                    log.info("  urls[{}]: urlCode={}, urlValue={}", info.hashCode(), info.getUrlCode(), info.getUrlValue());
                }
            }

            if (!SsoApiConstants.CODE_AUTH_SUCCESS.equals(result.getCode()))
            {
                log.error("[SDK→uc-agent] getUrls 业务失败：code={}, msg={}", result.getCode(), result.getMsg());
                throw new AuthException("获取亚信地址失败，keyType=" + keyType + "，code=" + result.getCode() + "，msg=" + result.getMsg());
            }

            // SDK getUrls 返回两种可能：
            // - 单 keyType 查询：数据直接在 urlAddress 字段（主要场景）
            // - 多 keyType 或全量查询：数据在 urls 列表里按 urlCode 匹配
            // 优先 urlAddress，兜底 urls 列表
            String url = result.getUrlAddress();
            if (url == null || url.isEmpty())
            {
                log.info("  urlAddress 为空，尝试从 urls 列表按 keyType={} 查找...", keyType);
                if (result.getUrls() != null)
                {
                    for (gov.zwfw.iam.dict.response.UrlInfo info : result.getUrls())
                    {
                        if (keyType.equals(info.getUrlCode()))
                        {
                            url = info.getUrlValue();
                            log.info("  从 urls 列表匹配到：urlCode={}, urlValue={}", info.getUrlCode(), info.getUrlValue());
                            break;
                        }
                    }
                }
            }

            if (url == null || url.isEmpty())
            {
                log.error("[SDK→uc-agent] getUrls：urlAddress 和 urls 列表均为空，keyType={}", keyType);
                throw new AuthException("获取亚信地址失败：urlAddress 和 urls 列表均为空，keyType=" + keyType);
            }

            log.info("[SDK→uc-agent] getUrls 成功：keyType={}, url={}", keyType, url);
            return url;
        }
        catch (AuthException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            log.error("[SDK→uc-agent] getUrls 网络/SDK异常，keyType={}", keyType, e);
            throw new AuthException("获取亚信地址异常：" + e.getMessage(), e);
        }
    }

    @Override
    public SsoUserInfoDto authenticateByTicket(String ticket)
    {
        log.info("票据认证开始，ticket 前8位：{}", ticket != null && ticket.length() >= 8 ? ticket.substring(0, 8) : ticket);
        ensureSdkInit();

        // Step 1: ticket → tokenSNO（这步已经验证成功了）
        String tokenSNO = exchangeTokenByTicket(ticket);

        // 亚信 uc-agent 二类接口(getNaturalUser/getCorpUser) 暂未全开，先让完整链路跑通验证
        // 当两个 try 块正常返回后，以下兜底不会执行

        // Step 2: 探测自然人或法人
        try
        {
            SsoUserInfoDto natural = getNaturalUser(tokenSNO);
            if (natural != null && natural.getNaturalUser() != null)
            {
                natural.setUserType("NATURAL");
                natural.setSsoUserId(natural.getNaturalUser().getCertKey());
                log.info("票据认证成功：自然人，certKey={}, userName={}", natural.getNaturalUser().getCertKey(), natural.getNaturalUser().getUserName());
                return natural;
            }
        }
        catch (Exception e)
        {
            log.warn("获取自然人信息失败（可能二类接口未全开）：{}", e.getMessage());
        }

        try
        {
            SsoUserInfoDto corp = getCorpUser(tokenSNO);
            if (corp != null && corp.getCorpUser() != null)
            {
                corp.setUserType("CORP");
                corp.setSsoUserId(corp.getCorpUser().getCertificateKey());
                log.info("票据认证成功：法人，certificateKey={}, corpName={}", corp.getCorpUser().getCertificateKey(), corp.getCorpUser().getCorpName());
                return corp;
            }
        }
        catch (Exception e)
        {
            log.warn("获取法人信息失败（可能二类接口未全开）：{}", e.getMessage());
        }

        // 当前兜底：用 tokenSNO 前 16 位当临时 ssoUserId，让 callback 流程先跑通
        log.warn("自然人/法人信息均获取失败，用 tokenSNO 兜底，允许用户先进入系统");
        SsoUserInfoDto fallback = new SsoUserInfoDto();
        fallback.setUserType("UNKNOWN");
        fallback.setSsoUserId("fallback_" + tokenSNO.substring(0, Math.min(16, tokenSNO.length())));
        return fallback;
    }

    /** ticket → tokenSNO（SDK: TacsAuthClient.getTokenWithTicket） */
    private String exchangeTokenByTicket(String ticket)
    {
        try
        {
            AuthRequest req = new AuthRequest();
            req.setTicketSNO(ticket);

            log.info("[SDK→uc-agent] 调 TacsAuthClient.getTokenWithTicket, ticket(前8位)={}", ticket != null && ticket.length() >= 8 ? ticket.substring(0, 8) : ticket);
            long t0 = System.currentTimeMillis();
            AuthResult result = TacsAuthClient.getInstance().getTokenWithTicket(req);
            long cost = System.currentTimeMillis() - t0;
            log.info("[SDK→uc-agent] getTokenWithTicket 返回 (耗时{}ms): code={}, msg={}", cost, result.getCode(), result.getMsg());

            if (!SsoApiConstants.CODE_AUTH_SUCCESS.equals(result.getCode()))
            {
                throw new AuthException("ticket 换取 token 失败：code=" + result.getCode() + "，msg=" + result.getMsg());
            }

            Token token = result.getToken();
            if (token == null || token.getTokenSNO() == null)
            {
                throw new AuthException("ticket 换取 token 失败：token 为空");
            }

            log.info("[SDK→uc-agent] getTokenWithTicket 成功：tokenSNO={}", token.getTokenSNO());
            return token.getTokenSNO();
        }
        catch (AuthException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            log.error("[SDK→uc-agent] getTokenWithTicket 网络/SDK异常", e);
            throw new AuthException("ticket 换取 token 异常：" + e.getMessage(), e);
        }
    }

    @Override
    public SsoUserInfoDto getNaturalUser(String tokenSNO)
    {
        try
        {
            ensureSdkInit();

            AuthRequest req = new AuthRequest();
            req.setTokenSNO(tokenSNO);
            log.info("[SDK→uc-agent] 调 TacsAuthClient.getNaturalUser, tokenSNO(前8位)={}", tokenSNO != null && tokenSNO.length() >= 8 ? tokenSNO.substring(0, 8) : tokenSNO);
            long t0 = System.currentTimeMillis();
            AuthResult result = TacsAuthClient.getInstance().getNaturalUser(req);
            long cost = System.currentTimeMillis() - t0;
            log.info("[SDK→uc-agent] getNaturalUser 返回 (耗时{}ms): code={}, msg={}", cost, result.getCode(), result.getMsg());

            if (!SsoApiConstants.CODE_USER_CENTER_SUCCESS.equals(result.getCode()))
            {
                throw new AuthException("获取自然人信息失败：code=" + result.getCode() + "，msg=" + result.getMsg());
            }

            // SDK 返回两层：getUser() 基础 + getUcInfoUser() 扩展
            AsxinNaturalUserDto dto = new AsxinNaturalUserDto();
            NaturalUser user = result.getUser();
            if (user != null)
            {
                dto.setUserId(user.getUserId());
                dto.setUserName(user.getUserName());
                dto.setCertType(user.getCertType());
                // updated by zhangxl on 20261028 拆成明文+原始密文两条路径，密文用于写 xxgk_user._SM 加密列
                String certNoRaw = user.getCertNo();
                dto.setCertNo(getPlainIfCipher(certNoRaw));
                dto.setCertNoCipher(getCipherIfCipher(certNoRaw));
                dto.setCertKey(user.getCertKey());
                dto.setCertEffDate(user.getCertEffDate());
                dto.setCertExpDate(user.getCertExpDate());
                // updated by zhangxl on 20261028 同上，拆明文+密文
                String mobileRaw = user.getUserMobile();
                dto.setUserMobile(getPlainIfCipher(mobileRaw));
                dto.setUserMobileCipher(getCipherIfCipher(mobileRaw));
                dto.setUserRealLvl(user.getUserRealLvl());
                dto.setUserEmail(user.getEmail());
                dto.setAddress(user.getAddress());  // SDK 基础信息里的联系地址
                // updated by zhangxl on 20261028 日志去掉 userMobile（敏感字段禁止出现在 INFO 日志）
                log.info("[SDK→uc-agent] getNaturalUser 基础字段：userName={}, certKey={}", user.getUserName(), user.getCertKey());
            }
            else
            {
                log.warn("[SDK→uc-agent] getNaturalUser: result.getUser() 为 null");
            }
            UcInfoUser extra = result.getUcInfoUser();
            if (extra != null)
            {
                if (dto.getUserEmail() == null) dto.setUserEmail(extra.getUserMail());
                dto.setUserBirthday(extra.getUserBirthday());
                dto.setUserSex(extra.getUserSex());
                dto.setUserEdu(extra.getUserEdu());
                dto.setUserHomeAddress(extra.getUserHomeAddress());
                dto.setUserLifeAddress(extra.getUserLifeAddress());
                dto.setUserWork(extra.getUserWork());
                dto.setUserSsiNo(extra.getUserSsiNo());
                dto.setUserSsiLocation(extra.getUserSsiLocation());
            }

            SsoUserInfoDto ssoUser = new SsoUserInfoDto();
            ssoUser.setNaturalUser(dto);
            return ssoUser;
        }
        catch (AuthException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            log.error("[SDK→uc-agent] getNaturalUser 网络/SDK异常，tokenSNO(前8位)={}", tokenSNO != null && tokenSNO.length() >= 8 ? tokenSNO.substring(0, 8) : tokenSNO, e);
            throw new AuthException("获取自然人信息异常：" + e.getMessage(), e);
        }
    }

    @Override
    public SsoUserInfoDto getCorpUser(String tokenSNO)
    {
        try
        {
            ensureSdkInit();

            AuthRequest req = new AuthRequest();
            req.setTokenSNO(tokenSNO);
            log.info("[SDK→uc-agent] 调 TacsAuthClient.getCorpUser, tokenSNO(前8位)={}", tokenSNO != null && tokenSNO.length() >= 8 ? tokenSNO.substring(0, 8) : tokenSNO);
            long t0 = System.currentTimeMillis();
            AuthResult result = TacsAuthClient.getInstance().getCorpUser(req);
            long cost = System.currentTimeMillis() - t0;
            log.info("[SDK→uc-agent] getCorpUser 返回 (耗时{}ms): code={}, msg={}", cost, result.getCode(), result.getMsg());

            if (!SsoApiConstants.CODE_USER_CENTER_SUCCESS.equals(result.getCode()))
            {
                throw new AuthException("获取法人信息失败：code=" + result.getCode() + "，msg=" + result.getMsg());
            }

            AsxinCorpUserDto dto = new AsxinCorpUserDto();
            Corporator corp = result.getCorp();
            if (corp != null)
            {
                dto.setCorpName(corp.getCorpName());
                dto.setCertificateSno(corp.getCertificateSno());
                dto.setCertificateKey(corp.getCertificateKey());
                dto.setCorpType(corp.getCorpType());
                dto.setLegalName(corp.getLegalName());
                // updated by zhangxl on 20261028 同上，拆明文+密文两条路径
                String legalMobileRaw = corp.getLegalMobile();
                dto.setLegalMobile(getPlainIfCipher(legalMobileRaw));
                dto.setLegalMobileCipher(getCipherIfCipher(legalMobileRaw));
                String legalCertNoRaw = corp.getLegalCertNo();
                dto.setLegalCertno(getPlainIfCipher(legalCertNoRaw));
                dto.setLegalCertnoCipher(getCipherIfCipher(legalCertNoRaw));
                dto.setLegalCertnoBeginDate(corp.getLegalCertnoBeginDate());
                dto.setLegalCertnoEndDate(corp.getLegalCertnoEndDate());
                dto.setAddress(corp.getAddress());  // SDK 法人信息里的企业注册地址
                log.info("[SDK→uc-agent] getCorpUser 基础字段：corpName={}, certificateKey={}, legalName={}", corp.getCorpName(), corp.getCertificateKey(), corp.getLegalName());
            }
            else
            {
                log.warn("[SDK→uc-agent] getCorpUser: result.getCorp() 为 null");
            }

            // CorpAccount（法人账号扩展信息）：corpStatus 企业状态等
            CorpAccount corpAcct = result.getCorpAccount();
            if (corpAcct != null)
            {
                dto.setCorpStatus(corpAcct.getCorpStatus());
                log.info("[SDK→uc-agent] getCorpUser CorpAccount：corpStatus={}", corpAcct.getCorpStatus());
            }

            SsoUserInfoDto ssoUser = new SsoUserInfoDto();
            ssoUser.setCorpUser(dto);
            return ssoUser;
        }
        catch (AuthException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            log.error("[SDK→uc-agent] getCorpUser 网络/SDK异常，tokenSNO(前8位)={}", tokenSNO != null && tokenSNO.length() >= 8 ? tokenSNO.substring(0, 8) : tokenSNO, e);
            throw new AuthException("获取法人信息异常：" + e.getMessage(), e);
        }
    }

    /**
     * 解密 SDK 二类接口返回的加密字段，返回明文
     * updated by zhangxl on 20261028 从 decryptIfCipher 拆出，语义更清晰
     *
     * 文档依据：SDK 手册 §7.4 加解密功能、§7.2 接口分级
     * - getNaturalUser / getCorpUser 是 vl=2.0 二类接口，敏感字段返回 SM4 密文（Base64）
     * - 用 ClientEncryUtil.decryptSM4(密文, access_secret) 解密
     * - access_secret 从 SDK 证书 tacs.cer 加载到 TacsHttpClient.accessSecret
     *
     * 安全设计：解密失败不抛异常，返回原值，兼容明文场景和 SDK 配置缺失场景
     *
     * @param cipher SDK 返回的密文（Base64）或明文
     * @return 解密后的明文，解密失败返回原值
     */
    private String getPlainIfCipher(String cipher)
    {
        if (cipher == null || cipher.isEmpty())
        {
            return cipher;
        }
        try
        {
            String plain = ClientEncryUtil.decryptSM4(cipher, TacsHttpClient.accessSecret);
            // 解密结果为空或等于原值，说明是明文或解密失败，返回原值
            if (plain == null || plain.isEmpty() || plain.equals(cipher))
            {
                return cipher;
            }
            log.debug("[SDK→uc-agent] SM4 解密成功（长度 {} → {}，前4位 ****）", cipher.length(), plain.length());
            return plain;
        }
        catch (Exception e)
        {
            // 解密失败（可能是明文、accessSecret 为空等），安全返回原值，不阻塞业务
            log.warn("[SDK→uc-agent] SM4 解密失败，保留原值（长度 {}，前4位 ****）：{}",
                    cipher.length(), e.getMessage());
            return cipher;
        }
    }

    /**
     * 如果 SDK 返回的是密文则返回原始密文，如果是明文则返回 null
     * updated by zhangxl on 20261028 新增，用于存亚信 SM4 原始密文到 xxgk_user 的 _SM 加密列
     *
     * 逻辑：尝试解密 → 解密成功且结果不等于原值 → 说明是密文 → 返回原始密文
     *       解密失败或等于原值 → 说明是明文或无法识别 → 返回 null
     *
     * @param value SDK 返回的值（可能是密文也可能是明文）
     * @return 原始 SM4 密文，明文场景返回 null
     */
    private String getCipherIfCipher(String value)
    {
        if (value == null || value.isEmpty())
        {
            return null;
        }
        try
        {
            String plain = ClientEncryUtil.decryptSM4(value, TacsHttpClient.accessSecret);
            if (plain != null && !plain.isEmpty() && !plain.equals(value))
            {
                // 解密成功且有变化 → 说明原始值是 SM4 密文
                return value;
            }
            // 明文场景或解密无变化 → 不存密文
            return null;
        }
        catch (Exception e)
        {
            // 解密异常 → 大概率是明文，不存密文
            return null;
        }
    }
}
