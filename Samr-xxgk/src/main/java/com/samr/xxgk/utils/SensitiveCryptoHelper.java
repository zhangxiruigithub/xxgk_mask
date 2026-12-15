package com.samr.xxgk.utils;

import javax.annotation.PostConstruct;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.samr.xxgk.config.SsoAuthConfig;
import com.samr.xxgk.domain.XxgkApply;
import com.samr.xxgk.domain.XxgkUser;

import gov.zwfw.iam.client.TacsHttpClient;
import gov.zwfw.iam.comm.ClientEncryUtil;

/**
 * 敏感字段加解密薄封装：统一委托亚信 SDK {@link ClientEncryUtil}（SM4），密钥取 {@link SsoAuthConfig#getAccessSecret()}（与 SSO 共用 access_secret）。
 *
 * <p>设计要点：
 * <ul>
 *   <li>不重新实现 SM4，直接复用 SDK；access_secret 与 SSO 登录解密共用同一密钥，保证密文可互解。</li>
 *   <li>加解密失败一律不抛异常、返回入参原值，避免阻塞业务（兼容明文、SDK 证书缺失等场景）。</li>
 *   <li>写入：明文 → encryptSM4 → 存 _SM 列；读取（内网详情/导出/PDF）：_SM → decryptSM4 → 回填明文属性。</li>
 * </ul>
 *
 * <p>20261128 敏感字段加密改造新增。
 */
@Component
public final class SensitiveCryptoHelper
{
    private static final Logger log = LoggerFactory.getLogger(SensitiveCryptoHelper.class);

    /** SM4 密钥：@PostConstruct 从 SsoAuthConfig 注入并缓存，避免依赖 SDK 懒加载初始化（内网录入不经过 SSO 时 SDK 未 init） */
    private static String sm4Secret;

    private final SsoAuthConfig ssoConfig;

    public SensitiveCryptoHelper(SsoAuthConfig ssoConfig)
    {
        this.ssoConfig = ssoConfig;
    }

    @PostConstruct
    public void init()
    {
        sm4Secret = ssoConfig.getAccessSecret();
    }

    /** 取密钥：优先配置值；SDK 已初始化时二者一致，配置缺失则降级 SDK 值 */
    private static String secret()
    {
        if (sm4Secret != null && !sm4Secret.isEmpty())
        {
            return sm4Secret;
        }
        return TacsHttpClient.accessSecret;
    }

    /**
     * 加密：明文 → SM4 密文（Base64）。失败返回原值。
     *
     * @param plain 明文
     * @return 密文；入参为空或加密失败时返回原值
     */
    public static String encrypt(String plain)
    {
        if (plain == null || plain.isEmpty())
        {
            return plain;
        }
        String secret = secret();
        if (secret == null || secret.isEmpty())
        {
            log.warn("[敏感字段] SM4 密钥为空，跳过加密");
            return plain;
        }
        try
        {
            return ClientEncryUtil.encryptSM4(plain, secret);
        }
        catch (Exception e)
        {
            log.warn("[敏感字段] SM4 加密失败，保留原值：{}", e.getMessage());
            return plain;
        }
    }

    /**
     * 解密：SM4 密文（Base64）→ 明文。失败或无变化返回原值。
     *
     * @param cipher 密文（或明文，兼容）
     * @return 明文；入参为空或解密失败时返回原值
     */
    public static String decrypt(String cipher)
    {
        if (cipher == null || cipher.isEmpty())
        {
            return cipher;
        }
        String secret = secret();
        if (secret == null || secret.isEmpty())
        {
            return cipher;
        }
        try
        {
            String plain = ClientEncryUtil.decryptSM4(cipher, secret);
            // 解密结果为空或等于原值，说明是明文或解密失败，返回原值
            if (plain == null || plain.isEmpty() || plain.equals(cipher))
            {
                return cipher;
            }
            return plain;
        }
        catch (Exception e)
        {
            log.warn("[敏感字段] SM4 解密失败，保留原值：{}", e.getMessage());
            return cipher;
        }
    }

    /**
     * 内网详情/导出/PDF 读取链路：把申请单的 _SM 密文解密后回填到明文字段。
     * 明文列已不再由 Mapper 加载，前端展示字段名不变，故在此回填，外网接口不得调用本方法。
     */
    public static void decryptApply(XxgkApply apply)
    {
        if (apply == null)
        {
            return;
        }
        apply.setNatureIdcardNo(decrypt(apply.getIdCardNoSm()));
        apply.setContactPhone(decrypt(apply.getContactPhoneSm()));
        apply.setContactEmail(decrypt(apply.getEmailSm()));
        apply.setContactAddress(decrypt(apply.getMailAddressSm()));
    }

    /**
     * 内网用户详情读取链路：把 XXGK_USER 的 _SM 密文解密后回填到明文字段，外网接口不得调用。
     */
    public static void decryptUser(XxgkUser user)
    {
        if (user == null)
        {
            return;
        }
        user.setIdCardNumber(decrypt(user.getIdCardNumberSm()));
        user.setPhone(decrypt(user.getPhoneSm()));
        user.setEmail(decrypt(user.getEmailSm()));
        user.setAddress(decrypt(user.getAddressSm()));
        user.setLegalCertNo(decrypt(user.getLegalCertNoSm()));
        user.setLegalMobile(decrypt(user.getLegalMobileSm()));
    }
}
