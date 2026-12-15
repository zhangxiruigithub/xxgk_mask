package com.samr.web.controller.xxgk;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.util.ResourceUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.samr.common.annotation.Anonymous;
import com.samr.common.core.controller.BaseController;
import com.samr.common.core.domain.AjaxResult;
import com.samr.xxgk.config.SsoAuthConfig;
import com.samr.xxgk.domain.XxgkUser;
import com.samr.xxgk.service.IXxgkUserService;
import com.samr.xxgk.utils.DesensitizeUtils;
import com.samr.xxgk.utils.SensitiveCryptoHelper;

import gov.zwfw.iam.auth.client.TacsAuthClient;
import gov.zwfw.iam.auth.request.AuthRequest;
import gov.zwfw.iam.auth.response.AuthResult;
import gov.zwfw.iam.client.TacsHttpClient;
import gov.zwfw.iam.dict.client.TacsDictClient;
import gov.zwfw.iam.dict.request.UrlRequest;
import gov.zwfw.iam.dict.response.UrlResult;
import gov.zwfw.iam.heart.client.TacsHeartClient;
import gov.zwfw.iam.heart.result.HeartResult;

/**
 * 亚信 SSO SDK 调试控制器（临时，联调完成后删除）
 *
 * 用途：在测试环境上直接用 SDK 调亚信接口，验证证书和通讯链路
 * 前端 login.vue 调试面板调用这些端点，返回 JSON 结果
 *
 * 注意：这些端点不需要登录，标 @Anonymous
 */
@RestController
@RequestMapping("/xxgk/auth/samr/debug")
public class SsoDebugController extends BaseController
{
    private static final Logger log = LoggerFactory.getLogger(SsoDebugController.class);

    @Autowired
    private SsoAuthConfig ssoAuthConfig;

    /** 仅用于 /insertTestUser 落库测试用户（临时调试） */
    @Autowired
    private IXxgkUserService xxgkUserService;

    /** SDK 是否已初始化 */
    private volatile boolean sdkInitialized = false;

    /**
     * 1. 证书信息 + SDK 初始化状态
     * 检查 tacs.cer 是否存在、SDK 是否已加载、证书字段是否正确
     */
    @Anonymous
    @GetMapping("/certInfo")
    public AjaxResult certInfo()
    {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("configuredBaseUrl", ssoAuthConfig.getBaseUrl());
        data.put("configuredLicensePath", ssoAuthConfig.getLicensePath());
        data.put("callbackUrl", ssoAuthConfig.getCallbackUrl());
        data.put("frontHomeUrl", ssoAuthConfig.getFrontHomeUrl());

        // 尝试找到 tacs.cer 文件
        File cerFile = resolveCerFile();
        data.put("cerFileExists", cerFile != null && cerFile.exists());
        if (cerFile != null)
        {
            data.put("cerFilePath", cerFile.getAbsolutePath());
            data.put("cerFileDir", cerFile.getParentFile().getAbsolutePath());
        }

        // SDK 初始化状态
        data.put("sdkInitialized", sdkInitialized);
        if (sdkInitialized)
        {
            data.put("accessId", TacsHttpClient.accessId);
            data.put("accessKeyMasked", mask(TacsHttpClient.accessKey));
            data.put("accessSecretMasked", mask(TacsHttpClient.accessSecret));
            data.put("licenseSn", TacsHttpClient.licenseSn);
            data.put("issuerSno", TacsHttpClient.issuerSno);
            data.put("issuerDate", TacsHttpClient.issuerDate);
            data.put("licenseExpire", TacsHttpClient.licenseExpire);
        }

        return AjaxResult.success(data);
    }

    /**
     * 2. SDK 初始化（加载证书）
     * 前端点"初始化SDK"按钮调这个
     */
    @Anonymous
    @GetMapping("/init")
    public AjaxResult initSdk()
    {
        if (sdkInitialized)
        {
            return AjaxResult.success("SDK已初始化，无需重复");
        }

        try
        {
            File cerFile = resolveCerFile();
            if (cerFile == null || !cerFile.exists())
            {
                return AjaxResult.error("找不到 tacs-test.cer 文件，请检查 license-path 配置");
            }

            String cerDir = cerFile.getParentFile().getAbsolutePath();
            String baseUrl = ssoAuthConfig.getBaseUrl();

            log.info("SDK 初始化：dir={}, baseUrl={}", cerDir, baseUrl);
            TacsHttpClient.init(cerDir, baseUrl);
            sdkInitialized = true;

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("accessId", TacsHttpClient.accessId);
            data.put("accessKeyMasked", mask(TacsHttpClient.accessKey));
            data.put("accessSecretMasked", mask(TacsHttpClient.accessSecret));
            data.put("licenseSn", TacsHttpClient.licenseSn);
            data.put("issuerSno", TacsHttpClient.issuerSno);
            data.put("issuerDate", TacsHttpClient.issuerDate);
            data.put("licenseExpire", TacsHttpClient.licenseExpire);

            return AjaxResult.success("SDK初始化成功", data);
        }
        catch (Exception e)
        {
            log.error("SDK 初始化失败", e);
            return AjaxResult.error("SDK初始化失败: " + e.getMessage());
        }
    }

    /**
     * 3. 心跳检测（一类接口，不签名不加密）
     */
    @Anonymous
    @GetMapping("/heart")
    public AjaxResult heart()
    {
        if (!ensureInit())
        {
            return AjaxResult.error("SDK未初始化，请先点击初始化");
        }

        Map<String, Object> data = new LinkedHashMap<>();
        try
        {
            long start = System.currentTimeMillis();
            HeartResult heart = TacsHeartClient.getInstance().getHeart();
            long cost = System.currentTimeMillis() - start;

            data.put("code", heart.getCode());
            data.put("msg", heart.getMsg());
            data.put("costMs", cost);
            data.put("success", "80000".equals(heart.getCode()));

            return AjaxResult.success(data);
        }
        catch (Exception e)
        {
            log.error("心跳检测失败", e);
            data.put("error", e.getMessage());
            return AjaxResult.error("心跳检测失败: " + e.getMessage());
        }
    }

    /**
     * 4. 获取地址服务（一类接口）
     * 参数 keyType: ACL102=自然人登录, ACL202=法人登录, ACL103=自然人登出, ACL106=信任传递
     */
    @Anonymous
    @GetMapping("/urls")
    public AjaxResult getUrls(@RequestParam(defaultValue = "ACL102") String keyType)
    {
        if (!ensureInit())
        {
            return AjaxResult.error("SDK未初始化，请先点击初始化");
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("keyType", keyType);

        try
        {
            long start = System.currentTimeMillis();
            UrlRequest req = new UrlRequest();
            req.setKeyType(keyType);
            UrlResult result = TacsDictClient.getInstance().getUrls(req);
            long cost = System.currentTimeMillis() - start;

            // 优先 urlAddress（单 keyType 查询 uc-agent 返回在这里），兜底 urls 列表
            String urlValue = result.getUrlAddress();
            if (urlValue == null || urlValue.isEmpty())
            {
                if (result.getUrls() != null)
                {
                    for (gov.zwfw.iam.dict.response.UrlInfo info : result.getUrls())
                    {
                        if (keyType.equals(info.getUrlCode()))
                        {
                            urlValue = info.getUrlValue();
                            break;
                        }
                    }
                }
            }

            data.put("code", result.getCode());
            data.put("urlFound", urlValue);
            data.put("urlAddress", result.getUrlAddress());
            data.put("urlsRaw", result.getUrls());
            data.put("costMs", cost);

            return AjaxResult.success(data);
        }
        catch (Exception e)
        {
            log.error("getUrls({}) 失败", keyType, e);
            data.put("error", e.getMessage());
            return AjaxResult.error("getUrls失败: " + e.getMessage());
        }
    }

    /**
     * 5. 批量获取所有地址（ACL102/ACL202/ACL103/ACL106/ACL206）
     */
    @Anonymous
    @GetMapping("/urls/all")
    public AjaxResult getAllUrls()
    {
        if (!ensureInit())
        {
            return AjaxResult.error("SDK未初始化，请先点击初始化");
        }

        String[][] acls = {
                {"ACL102", "自然人登录"},
                {"ACL202", "法人登录"},
                {"ACL103", "自然人登出"},
                {"ACL106", "自然人信任传递"},
                {"ACL206", "法人信任传递"}
        };

        Map<String, Object> data = new LinkedHashMap<>();
        for (String[] acl : acls)
        {
            Map<String, Object> item = new LinkedHashMap<>();
            try
            {
                UrlRequest req = new UrlRequest();
                req.setKeyType(acl[0]);
                UrlResult result = TacsDictClient.getInstance().getUrls(req);
                item.put("code", result.getCode());
                item.put("url", result.getUrlAddress());
            }
            catch (Exception e)
            {
                item.put("error", e.getMessage());
            }
            data.put(acl[0] + "_" + acl[1], item);
        }

        return AjaxResult.success(data);
    }

    /**
     * 6. 伪造 ticket 测试 getTokenWithTicket（二类接口，预期失败）
     * 验证签名加密链路是否通畅
     */
    @Anonymous
    @GetMapping("/fakeTicket")
    public AjaxResult fakeTicket(@RequestParam(defaultValue = "fake_ticket_test") String ticket)
    {
        if (!ensureInit())
        {
            return AjaxResult.error("SDK未初始化，请先点击初始化");
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("ticket", ticket);

        try
        {
            long start = System.currentTimeMillis();
            AuthRequest req = new AuthRequest();
            req.setTicketSNO(ticket);
            AuthResult result = TacsAuthClient.getInstance().getTokenWithTicket(req);
            long cost = System.currentTimeMillis() - start;

            data.put("code", result.getCode());
            data.put("msg", result.getMsg());
            data.put("costMs", cost);
            data.put("note", "如果亚信拒绝了伪造ticket，说明签名链路正常");

            return AjaxResult.success(data);
        }
        catch (Exception e)
        {
            log.error("fakeTicket 失败（预期行为）", e);
            data.put("error", e.getMessage());
            data.put("note", "伪造ticket被拒绝是正常的，说明SDK签名链路通了");
            return AjaxResult.success(data);
        }
    }

    /**
     * 7. 完整登录流程入口（直接跳亚信登录页）
     * 和 /xxgk/auth/samr/login 一样，但返回 URL 不做 302，方便前端调试
     */
    @Anonymous
    @GetMapping("/loginUrl")
    public AjaxResult loginUrl(@RequestParam(defaultValue = "ACL102") String keyType)
    {
        if (!ensureInit())
        {
            return AjaxResult.error("SDK未初始化，请先点击初始化");
        }

        Map<String, Object> data = new LinkedHashMap<>();
        try
        {
            UrlRequest req = new UrlRequest();
            req.setKeyType(keyType);
            UrlResult result = TacsDictClient.getInstance().getUrls(req);

            // 优先 urlAddress（单 keyType 查询 uc-agent 返回在这里），兜底 urls 列表
            String loginUrl = result.getUrlAddress();
            if (loginUrl == null)
            {
                if (result.getUrls() != null)
                {
                    for (gov.zwfw.iam.dict.response.UrlInfo info : result.getUrls())
                    {
                        if (keyType.equals(info.getUrlCode()))
                        {
                            loginUrl = info.getUrlValue();
                            break;
                        }
                    }
                }
            }
            String backUrl = ssoAuthConfig.getCallbackUrl();

            data.put("loginUrl", loginUrl);
            data.put("backUrl", backUrl);
            data.put("fullRedirectUrl", loginUrl + "?backUrl=" + java.net.URLEncoder.encode(backUrl, "UTF-8"));
            data.put("note", "在浏览器中打开 fullRedirectUrl 即可走完整登录流程");

            return AjaxResult.success(data);
        }
        catch (Exception e)
        {
            log.error("获取登录URL失败", e);
            return AjaxResult.error("获取登录URL失败: " + e.getMessage());
        }
    }

    /**
     * 10. 插入测试用户（敏感字段自加密）—— 仅用于本地验证"内网详情解密回填"链路，联调完成后删除本方法
     *
     * <p>流程：先 ensureInit 加载证书（accessSecret 非空），再用 {@link SensitiveCryptoHelper#encrypt}
     * 对 6 个敏感字段逐一自加密存 _SM，同步生成 _MASK，经 xxgkUserService 落库。
     * 返回 userId 与明文参照 + 回环解密校验，供 GET /xxgk/user/{userId} 核对解密结果。
     */
    @Anonymous
    @GetMapping("/insertTestUser")
    public AjaxResult insertTestUser()
    {
        // 1) accessSecret 为空时 encrypt 会降级返回明文，必须拦截，否则测出的不是真密文
        if (!ensureInit() || TacsHttpClient.accessSecret == null || TacsHttpClient.accessSecret.isEmpty())
        {
            return AjaxResult.error("SDK 未初始化或 accessSecret 为空，无法生成真实密文。请先调 /xxgk/auth/samr/debug/init 并确认 accessSecretMasked 非空");
        }
        // 加密有效性自检：encrypt 结果必须异于明文
        if ("probe-decrypt".equals(SensitiveCryptoHelper.encrypt("probe-decrypt")))
        {
            return AjaxResult.error("SM4 加密降级（返回明文），当前 accessSecret 无效，请检查证书后重试");
        }

        // 2) 测试明文（可识别、便于解密后比对）
        String authUserId = "test-decrypt-" + System.currentTimeMillis();
        String idCard = "110101199003072339";
        String phone = "13812345678";
        String email = "decrypt-test@example.com";
        String address = "北京市海淀区中关村大街1号解密测试地址";
        String legalCertNo = "91110108MA01TEST01";
        String legalMobile = "13998765432";

        XxgkUser u = new XxgkUser();
        u.setAuthUserId(authUserId);
        u.setAuthUserKey(authUserId + "-key");
        u.setUserType("1");
        u.setNatureName("解密测试员");
        u.setIdCardType("01");
        u.setUserRealLvl("2");
        u.setDeletedFlg(0);

        // 身份证号
        u.setIdCardNumber(idCard);
        u.setIdCardNumberSm(SensitiveCryptoHelper.encrypt(idCard));
        u.setIdCardNumberMask(DesensitizeUtils.idCard(idCard));
        // 手机号
        u.setPhone(phone);
        u.setPhoneSm(SensitiveCryptoHelper.encrypt(phone));
        u.setPhoneMask(DesensitizeUtils.phone(phone));
        // 邮箱
        u.setEmail(email);
        u.setEmailSm(SensitiveCryptoHelper.encrypt(email));
        u.setEmailMask(DesensitizeUtils.email(email));
        // 地址
        u.setAddress(address);
        u.setAddressSm(SensitiveCryptoHelper.encrypt(address));
        u.setAddressMask(DesensitizeUtils.maskMiddle(address, 6, 6));
        // 法人证件号 / 法人手机号（自然人也补齐，覆盖全部 6 个敏感字段的解密链路）
        u.setLegalCertNo(legalCertNo);
        u.setLegalCertNoSm(SensitiveCryptoHelper.encrypt(legalCertNo));
        u.setLegalCertNoMask(DesensitizeUtils.maskMiddle(legalCertNo, 4, 4));
        u.setLegalMobile(legalMobile);
        u.setLegalMobileSm(SensitiveCryptoHelper.encrypt(legalMobile));
        u.setLegalMobileMask(DesensitizeUtils.phone(legalMobile));

        // 3) 落库：insertXxgkUser 为纯透传，不会覆盖 _SM/_MASK
        xxgkUserService.insertXxgkUser(u);

        // 4) 组装返回：明文参照 + 回环解密校验 + 查库/清理 SQL
        Map<String, Object> ref = new LinkedHashMap<>();
        ref.put("idCard", roundTrip(idCard));
        ref.put("phone", roundTrip(phone));
        ref.put("email", roundTrip(email));
        ref.put("address", roundTrip(address));
        ref.put("legalCertNo", roundTrip(legalCertNo));
        ref.put("legalMobile", roundTrip(legalMobile));

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("userId", u.getUserId());
        data.put("authUserId", authUserId);
        data.put("plaintextReference", ref);
        data.put("verifySql", "SELECT USER_ID, AUTH_USER_ID, ID_CARD_NUMBER_SM, PHONE_SM, EMAIL_SM, ADDRESS_SM, LEGAL_CERT_NO_SM, LEGAL_MOBILE_SM, ID_CARD_NUMBER_MASK, PHONE_MASK FROM ZFXXGK.XXGK_USER WHERE USER_ID = " + u.getUserId() + ";");
        data.put("cleanupSql", "DELETE FROM ZFXXGK.XXGK_USER WHERE AUTH_USER_ID LIKE 'test-decrypt-%';");

        log.info("[测试用户] 已插入自加密测试用户 userId={}, authUserId={}", u.getUserId(), authUserId);
        return AjaxResult.success("测试用户已插入（敏感字段为 SM4 自加密密文），userId=" + u.getUserId(), data);
    }

    /** 单字段加密→解密回环校验，返回明文/解密结果/是否一致 */
    private Map<String, Object> roundTrip(String plain)
    {
        String sm = SensitiveCryptoHelper.encrypt(plain);
        String dec = SensitiveCryptoHelper.decrypt(sm);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("plain", plain);
        m.put("decrypted", dec);
        m.put("roundTripOk", plain.equals(dec));
        return m;
    }

    // ===== 私有方法 =====

    /** 确保SDK已初始化 */
    private boolean ensureInit()
    {
        if (sdkInitialized)
        {
            return true;
        }
        try
        {
            File cerFile = resolveCerFile();
            if (cerFile == null || !cerFile.exists())
            {
                log.error("tacs-test.cer 不存在");
                return false;
            }
            String cerDir = cerFile.getParentFile().getAbsolutePath();
            TacsHttpClient.init(cerDir, ssoAuthConfig.getBaseUrl());
            sdkInitialized = true;
            log.info("SDK 自动初始化成功, accessId={}", TacsHttpClient.accessId);
            return true;
        }
        catch (Exception e)
        {
            log.error("SDK 自动初始化失败", e);
            return false;
        }
    }

    /** 解析 tacs-test.cer 文件路径 */
    private File resolveCerFile()
    {
        String path = ssoAuthConfig.getLicensePath();
        if (path == null || path.isEmpty())
        {
            return null;
        }

        // classpath:tacs-test.cer → 用 Spring 工具解析
        if (path.startsWith("classpath:"))
        {
            try
            {
                String resourcePath = path.substring("classpath:".length());
                // 先尝试从 classpath 解析为文件
                ClassPathResource resource = new ClassPathResource(resourcePath);
                return resource.getFile();
            }
            catch (Exception e)
            {
                log.warn("classpath 解析失败: {}，尝试用 ResourceUtils", e.getMessage());
                try
                {
                    return ResourceUtils.getFile(path);
                }
                catch (Exception ex)
                {
                    log.error("无法解析证书路径: {}", path, ex);
                    return null;
                }
            }
        }

        // 绝对路径直接用
        File file = new File(path);
        if (file.exists())
        {
            return file;
        }

        // 尝试作为目录处理（SDK 内部会拼 /tacs-test.cer）
        File cerInDir = new File(path, "tacs-test.cer");
        if (cerInDir.exists())
        {
            return cerInDir;
        }

        return file;
    }

    /** 脱敏 */
    private String mask(String s)
    {
        if (s == null || s.isEmpty())
        {
            return "(null)";
        }
        if (s.length() <= 8)
        {
            return "***";
        }
        return s.substring(0, 4) + "..." + s.substring(s.length() - 4) + " (len=" + s.length() + ")";
    }
}
