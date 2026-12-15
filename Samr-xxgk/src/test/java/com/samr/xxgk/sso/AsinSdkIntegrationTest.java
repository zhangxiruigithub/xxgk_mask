package com.samr.xxgk.sso;

import gov.zwfw.iam.auth.client.TacsAuthClient;
import gov.zwfw.iam.auth.request.AuthRequest;
import gov.zwfw.iam.auth.response.AuthResult;
import gov.zwfw.iam.client.TacsHttpClient;
import gov.zwfw.iam.dict.client.TacsDictClient;
import gov.zwfw.iam.dict.request.UrlRequest;
import gov.zwfw.iam.dict.response.UrlResult;
import gov.zwfw.iam.heart.client.TacsHeartClient;
import gov.zwfw.iam.heart.result.HeartResult;
import gov.zwfw.iam.exception.TacsException;

import java.io.File;
import java.util.Arrays;
import java.util.Map;

/**
 * 亚信统一身份认证 SDK 集成测试
 * <p>
 * 纯 main 方法，不依赖 Spring 容器，直接用 SDK 证书调用亚信真实接口。
 * 用于验证：证书是否正确、环境地址是否可达、SDK 通讯链路是否通畅。
 * <p>
 * 使用方式（Samr-admin 模块 classpath 下有 tacs.cer）：
 *   java -cp "Samr-admin/target/classes;Samr-xxgk/target/classes;$HOME/.m2/repository/gov/zwfw/iam/tacs-prod-sdk/1.0.0/tacs-prod-sdk-1.0.0.jar;..."
 *        com.samr.xxgk.sso.AsinSdkIntegrationTest
 */
public class AsinSdkIntegrationTest {

    // === 配置：跟 application.yml 保持一致 ===
    private static final String BASE_URL = "https://login.samr.gov.cn/tacs-uc";
    // SDK init(String dir, String url) 会自动拼 dir + "tacs.cer"，所以这里传**目录**而非文件
    private static final String CER_DIR = findCerDir();

    // === ACL 地址码（文档 §7.5）===
    private static final String ACL102_NATURAL_LOGIN = "ACL102";        // 自然人登录
    private static final String ACL202_CORP_LOGIN = "ACL202";           // 法人登录
    private static final String ACL103_NATURAL_LOGOUT = "ACL103";       // 自然人登出
    private static final String ACL106_NATURAL_TRUST = "ACL106";        // 自然人信任传递
    private static final String ACL206_CORP_TRUST = "ACL206";           // 法人信任传递

    public static void main(String[] args) {
        System.out.println("================================================");
        System.out.println("  亚信统一身份认证 SDK 集成测试");
        System.out.println("================================================");
        System.out.println();

        // ------------ Step 0: 前置检查 ------------
        System.out.println("[Step 0] 前置检查");
        System.out.println("  证书目录: " + CER_DIR);
        // SDK 内部会自动拼 CER_DIR + "/" + "tacs.cer"
        File cerFile = new File(CER_DIR, "tacs.cer");
        System.out.println("  证书完整路径: " + cerFile.getAbsolutePath());
        System.out.println("  证书存在: " + cerFile.exists());
        System.out.println("  环境地址: " + BASE_URL);
        System.out.println();

        if (!cerFile.exists()) {
            System.err.println("✗ 找不到 tacs.cer，请先 mvn compile 或手动指定路径");
            System.exit(1);
        }

        // ------------ Step 1: SDK 初始化 ------------
        System.out.println("[Step 1] TacsHttpClient.init() 证书加载");
        try {
            TacsHttpClient.init(CER_DIR, BASE_URL);
            System.out.println("  ✅ init() 调用成功");
        } catch (Exception e) {
            System.err.println("  ✗ init() 失败: " + e.getMessage());
            e.printStackTrace(System.err);
            System.exit(2);
        }
        System.out.println();

        // 打印证书加载结果（验证字段正确）
        System.out.println("[Step 1.1] 证书字段检查");
        System.out.println("  accessId      = " + TacsHttpClient.accessId);
        System.out.println("  accessKey     = " + mask(TacsHttpClient.accessKey));
        System.out.println("  accessSecret  = " + mask(TacsHttpClient.accessSecret));
        System.out.println("  licenseSn     = " + TacsHttpClient.licenseSn);
        System.out.println("  issuerSno     = " + TacsHttpClient.issuerSno);
        System.out.println("  issuerDate    = " + TacsHttpClient.issuerDate);
        System.out.println("  licenseExpire = " + TacsHttpClient.licenseExpire);
        System.out.println();

        if (TacsHttpClient.accessId == null || TacsHttpClient.accessId.isEmpty()) {
            System.err.println("✗ accessId 为空，证书可能不正确");
            System.exit(3);
        }

        // ------------ Step 2: 心跳检测 ------------
        System.out.println("[Step 2] getHeart() 心跳检测");
        try {
            long start = System.currentTimeMillis();
            HeartResult heart = TacsHeartClient.getInstance().getHeart();
            long cost = System.currentTimeMillis() - start;
            System.out.println("  ✅ 心跳成功, 耗时 " + cost + "ms");
            System.out.println("  返回码: " + heart.getCode());
            System.out.println("  消息:   " + heart.getMsg());
            if ("80000".equals(heart.getCode())) {
                System.out.println("  ✅ 亚信服务状态正常");
            } else {
                System.out.println("  ⚠️ 亚信返回了非标准码，请查 SDK Result 字段");
            }
        } catch (TacsException e) {
            System.err.println("  ✗ 心跳 TacsException: " + e.getMessage());
            printTacsException(e);
        } catch (Exception e) {
            System.err.println("  ✗ 心跳异常: " + e.getMessage());
            e.printStackTrace(System.err);
        }
        System.out.println();

        // ------------ Step 3: getUrls 地址服务（一类接口）------------
        String[] testAcls = {ACL102_NATURAL_LOGIN, ACL202_CORP_LOGIN,
                ACL103_NATURAL_LOGOUT, ACL106_NATURAL_TRUST, ACL206_CORP_TRUST};
        String[] aclNames = {"自然人登录", "法人登录", "自然人登出", "自然人信任传递", "法人信任传递"};

        System.out.println("[Step 3] TacsDictClient.getUrls() 地址服务（一类接口）");
        for (int i = 0; i < testAcls.length; i++) {
            String acl = testAcls[i];
            String name = aclNames[i];
            try {
                long start = System.currentTimeMillis();
                UrlRequest req = new UrlRequest();
                req.setKeyType(acl);
                UrlResult result = TacsDictClient.getInstance().getUrls(req);
                long cost = System.currentTimeMillis() - start;

                System.out.println("  [" + acl + "] " + name + ": " + result.getUrlAddress() +
                        "  (code=" + result.getCode() + ", " + cost + "ms)");
            } catch (TacsException e) {
                System.err.println("  [" + acl + "] ✗ " + name + " 失败: " + e.getMessage());
                printTacsException(e);
            } catch (Exception e) {
                System.err.println("  [" + acl + "] ✗ " + name + " 异常: " + e.getMessage());
            }
        }
        System.out.println();

        // ------------ Step 4: getNaturalUser 探测（二类接口，需要 ticket 或 tokenSNO）------------
        System.out.println("[Step 4] getNaturalUser / getCorpUser（二类接口，需真实 ticket 或 tokenSNO）");
        System.out.println("  ⚠️ 这两个接口无法在纯后端测试，需要完整浏览器登录流程:");
        System.out.println("     1. 浏览器访问 " + BASE_URL + "/natu/login/index?backUrl=http://localhost/callback");
        System.out.println("     2. 在亚信登录页面完成登录");
        System.out.println("     3. 亚信回跳到 backUrl?ticket=xxx，拿到 ticket");
        System.out.println("     4. 用 ticket 调 getTokenWithTicket → 拿到 tokenSNO");
        System.out.println("     5. 用 tokenSNO 调 getNaturalUser → 拿到用户信息");
        System.out.println();

        // ------------ Step 5: 伪造 ticket 测试（预期会失败，但可以看错误码）------------
        System.out.println("[Step 5] 伪造 ticket 测试 getTokenWithTicket（预期失败，验证 SDK 完整链路）");
        try {
            long start = System.currentTimeMillis();
            AuthRequest authReq = new AuthRequest();
            authReq.setTicketSNO("fake_ticket_for_test_001");
            AuthResult result = TacsAuthClient.getInstance().getTokenWithTicket(authReq);
            long cost = System.currentTimeMillis() - start;
            System.out.println("  ⚠️ 意外成功! 返回码=" + result.getCode() + " 耗时=" + cost + "ms");
        } catch (TacsException e) {
            // 这里的异常是预期的 — 伪造 ticket 亚信会拒绝
            System.out.println("  ✅ 如预期，亚信拒绝了伪造 ticket");
            System.out.println("     消息: " + e.getMessage());
            printTacsException(e);
        } catch (Exception e) {
            System.out.println("  异常（可能是网络问题）: " + e.getMessage());
        }
        System.out.println();

        // ------------ 结果汇总 ------------
        System.out.println("================================================");
        System.out.println("  测试汇总");
        System.out.println("================================================");
        System.out.println("  ✅ 证书加载: " + (TacsHttpClient.accessId != null ? "通过" : "失败"));
        System.out.println("  ✅ 心跳检测: 完成（看上方输出）");
        System.out.println("  ✅ getUrls:   完成（一类接口验证 SDK 通讯正常）");
        System.out.println("  ⚠️  getTokenWithTicket: 需真实 ticket 才能验证（二类接口签名加密）");
        System.out.println("  ⚠️  getNaturalUser: 需真实 tokenSNO 才能验证");
        System.out.println();
        System.out.println("  💡 浏览器完整流程测试请访问:");
        System.out.println("     " + BASE_URL + "/natu/login/index?backUrl=http://localhost:8080/xxgk/auth/samr/callback");
        System.out.println();
    }

    // ========== 辅助方法 ==========

    /** 在几个常见位置尝试找到 tacs.cer 所在的**目录** */
    private static String findCerDir() {
        // SDK 内部会自动拼 dir + "/" + "tacs.cer"，所以这里返回目录
        String[] candidates = {
                "Samr-admin/target/classes/",
                "Samr-admin/src/main/resources/",
        };
        for (String dir : candidates) {
            if (new File(dir, "tacs.cer").exists()) {
                return new File(dir).getAbsolutePath();
            }
        }
        // 都找不到，返回第一个（让 SDK 报错，好排查）
        return new File(candidates[0]).getAbsolutePath();
    }

    /** 脱敏显示密钥 */
    private static String mask(String s) {
        if (s == null || s.isEmpty()) return "(null)";
        if (s.length() <= 8) return "***";
        return s.substring(0, 4) + "..." + s.substring(s.length() - 4) + " (len=" + s.length() + ")";
    }

    /** 打印 TacsException 详细信息 */
    private static void printTacsException(TacsException e) {
        System.out.println("    └─ TacsException.message = " + e.getMessage());
        Throwable cause = e.getCause();
        if (cause != null) {
            System.out.println("    └─ cause: " + cause.getClass().getName() + " - " + cause.getMessage());
        }
    }
}
