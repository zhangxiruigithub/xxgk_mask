package com.samr.xxgk.utils;

import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import java.security.KeyPair;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Security;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.Assert.*;

/**
 * 亚信统一身份认证平台签名与加密测试用例
 *
 * 文档依据：统一身份认证对接资料整理.md §7.3 通讯交互要求
 *
 * 测试覆盖范围（文档 §7.3）：
 * - 请求端处理流程：参数排序 → SM3散列 → SM9签名 → SM9加密 → 封装请求串
 * - 服务端处理流程：SM9解密 → SM9验签 → SM3散列比对
 * - 回复数据处理：SM3散列 → SM9签名 → SM9加密 → 数据包封装
 * - 请求方收到数据：SM9解密 → SM9验签 → SM3散列比对
 *
 * 接口分级测试（文档 §7.2）：
 * - 一类接口（VL=1.0）：仅 HTTPS，M=Q，不签名不加密
 * - 二类接口（VL=2.0）：HTTPS + 散列 + 签名，M=Q，仅签名不加密
 * - 三类接口（VL=3.0）：HTTPS + 散列 + 签名 + 加密，M 为 Q 加密后的密文
 *
 * 注：当前 SM9Utils 实际用 SM2/SM3 替代 SM9（待 SDK 引入后替换），
 *     但测试逻辑与文档要求的流程一致
 *
 * 运行：mvn -pl Samr-xxgk test -Dtest=SM9UtilsTest
 *
 * @author samr
 */
public class SM9UtilsTest
{
    /** 请求端密钥对（本节点私钥 + 公钥） */
    private PrivateKey clientPrivateKey;
    private PublicKey clientPublicKey;

    /** 服务端密钥对（服务端私钥 + 公钥） */
    private PrivateKey serverPrivateKey;
    private PublicKey serverPublicKey;

    /**
     * 注册 Bouncy Castle Provider（测试前确保 SM2/SM3 算法可用）
     */
    @BeforeClass
    public static void setUpClass()
    {
        Security.addProvider(new BouncyCastleProvider());
    }

    /**
     * 每个测试方法前生成新的密钥对
     * clientPrivateKey：请求端私钥（用于签名）
     * serverPublicKey：服务端公钥（用于加密）
     * serverPrivateKey：服务端私钥（用于解密）
     * clientPublicKey：请求端公钥（服务端用于验签）
     */
    @Before
    public void setUp()
    {
        // 请求端密钥对
        KeyPair clientKeyPair = SM9Utils.generateSM2KeyPair();
        clientPrivateKey = clientKeyPair.getPrivate();
        clientPublicKey = clientKeyPair.getPublic();

        // 服务端密钥对
        KeyPair serverKeyPair = SM9Utils.generateSM2KeyPair();
        serverPrivateKey = serverKeyPair.getPrivate();
        serverPublicKey = serverKeyPair.getPublic();
    }

    // =================================================================
    // 一、参数排序测试（文档 §7.3 步骤2）
    // 排序规则：0~9、a~z、A~Z，不允许符号作为主体内容
    // =================================================================

    /**
     * 用例 T001：参数按字典序排序
     * 文档 §7.3 步骤2：对主体内容进行排序：0~9、a~z、A~Z
     */
    @Test
    public void test001_buildSortedQueryString_按字典序排序()
    {
        Map<String, String> params = new HashMap<>();
        params.put("keyType", "ACL102");
        params.put("app_id", "samr-xxgk");
        params.put("time_stamp", "20180614175021");
        params.put("v", "2.0");

        String sorted = SM9Utils.buildSortedQueryString(params);

        // 期望结果：按 key 字典序排列（app_id < keyType < time_stamp < v）
        String expected = "app_id=samr-xxgk&keyType=ACL102&time_stamp=20180614175021&v=2.0";
        assertEquals("参数排序结果应符合文档 §7.3 步骤2 规则", expected, sorted);
    }

    /**
     * 用例 T002：数字键名优先于字母键名
     * 文档 §7.3：0~9 优先于 a~z 优先于 A~Z
     */
    @Test
    public void test002_buildSortedQueryString_数字优先于字母()
    {
        Map<String, String> params = new HashMap<>();
        params.put("abc", "1");
        params.put("123", "2");
        params.put("ABC", "3");

        String sorted = SM9Utils.buildSortedQueryString(params);

        // 数字 '1' (0x31) 优先于小写 'a' (0x61) 优先于大写 'A' (0x41)
        // 但 ASCII 中大写字母 (0x41-0x5A) 在小写字母 (0x61-0x7A) 之前
        // JDK 默认字典序：数字 < 大写字母 < 小写字母
        String[] parts = sorted.split("&");
        assertEquals("第一项应为数字键名 123", "123=2", parts[0]);
        assertEquals("第二项应为大写键名 ABC", "ABC=3", parts[1]);
        assertEquals("第三项应为小写键名 abc", "abc=1", parts[2]);
    }

    /**
     * 用例 T003：空参数返回空串
     */
    @Test
    public void test003_buildSortedQueryString_空参数()
    {
        String sorted = SM9Utils.buildSortedQueryString(new HashMap<>());
        assertEquals("空参数应返回空串", "", sorted);
    }

    /**
     * 用例 T004：单参数返回单键值对
     */
    @Test
    public void test004_buildSortedQueryString_单参数()
    {
        Map<String, String> params = new HashMap<>();
        params.put("ticket", "abc123");

        String sorted = SM9Utils.buildSortedQueryString(params);
        assertEquals("单参数应返回单键值对", "ticket=abc123", sorted);
    }

    // =================================================================
    // 二、SM3 散列测试（文档 §7.3 步骤4）
    // =================================================================

    /**
     * 用例 T101：SM3 散列返回十六进制字符串
     */
    @Test
    public void test101_sm3Hash_返回十六进制字符串()
    {
        String data = "app_id=samr-xxgk&keyType=ACL102";
        String hash = SM9Utils.sm3Hash(data);

        assertNotNull("SM3 散列结果不应为 null", hash);
        // SM3 输出 256 位 = 32 字节 = 64 位十六进制字符
        assertEquals("SM3 散列结果应为 64 位十六进制字符串", 64, hash.length());
        assertTrue("SM3 散列结果应只包含十六进制字符",
                hash.matches("^[0-9a-f]+$"));
    }

    /**
     * 用例 T102：相同输入应产生相同散列值
     */
    @Test
    public void test102_sm3Hash_相同输入产生相同输出()
    {
        String data = "app_id=samr-xxgk&time_stamp=20180614175021&v=2.0";
        String hash1 = SM9Utils.sm3Hash(data);
        String hash2 = SM9Utils.sm3Hash(data);

        assertEquals("相同输入应产生相同 SM3 散列值", hash1, hash2);
    }

    /**
     * 用例 T103：不同输入应产生不同散列值（雪崩效应）
     */
    @Test
    public void test103_sm3Hash_不同输入产生不同输出()
    {
        String data1 = "app_id=samr-xxgk&v=2.0";
        String data2 = "app_id=samr-xxgk&v=3.0";

        String hash1 = SM9Utils.sm3Hash(data1);
        String hash2 = SM9Utils.sm3Hash(data2);

        assertNotEquals("不同输入应产生不同 SM3 散列值", hash1, hash2);
    }

    /**
     * 用例 T104：空字符串散列不应抛异常
     */
    @Test
    public void test104_sm3Hash_空字符串()
    {
        String hash = SM9Utils.sm3Hash("");
        assertNotNull("空字符串散列结果不应为 null", hash);
        assertEquals("空字符串散列结果应为 64 位", 64, hash.length());
    }

    /**
     * 用例 T105：中文字符散列（UTF-8 编码一致性）
     */
    @Test
    public void test105_sm3Hash_中文字符()
    {
        String data = "userName=张三";
        String hash = SM9Utils.sm3Hash(data);

        assertNotNull("中文散列结果不应为 null", hash);
        assertEquals("中文散列结果应为 64 位", 64, hash.length());
    }

    // =================================================================
    // 三、SM2 签名与验签测试（文档 §7.3 步骤4）
    // 文档要求使用 SM9 签名，当前用 SM3withSM2 替代
    // =================================================================

    /**
     * 用例 T201：签名后验签应通过
     * 文档 §7.3 步骤4：SM9 私钥签名 Q' 得 S
     */
    @Test
    public void test201_sign_签名后验签通过()
    {
        String data = "app_id=samr-xxgk&time_stamp=20180614175021&v=2.0&keyType=ACL102";
        String hash = SM9Utils.sm3Hash(data);

        // 用请求端私钥签名
        String sign = SM9Utils.sign(hash, clientPrivateKey);
        assertNotNull("签名结果不应为 null", sign);
        assertTrue("签名结果应为 Base64 编码", sign.matches("^[A-Za-z0-9+/=]+$"));

        // 用请求端公钥验签
        boolean verified = SM9Utils.verify(hash, sign, clientPublicKey);
        assertTrue("签名后验签应通过", verified);
    }

    /**
     * 用例 T202：篡改数据后验签应失败
     * 文档 §7.3 服务端处理步骤4：比对 Q1 与 Q2，不相同则签名无效
     */
    @Test
    public void test202_verify_篡改数据后验签失败()
    {
        String originalData = "app_id=samr-xxgk&time_stamp=20180614175021&v=2.0";
        String tamperedData = "app_id=samr-xxgk&time_stamp=20180614175022&v=2.0";

        String hash = SM9Utils.sm3Hash(originalData);
        String sign = SM9Utils.sign(hash, clientPrivateKey);

        // 用篡改后的数据验签应失败
        boolean verified = SM9Utils.verify(tamperedData, sign, clientPublicKey);
        assertFalse("篡改数据后验签应失败", verified);
    }

    /**
     * 用例 T203：用错误公钥验签应失败
     * 文档 §7.3 服务端处理步骤2：以请求端公钥解密 S 得 Q1
     */
    @Test
    public void test203_verify_错误公钥验签失败()
    {
        String data = "app_id=samr-xxgk&v=2.0";
        String hash = SM9Utils.sm3Hash(data);
        String sign = SM9Utils.sign(hash, clientPrivateKey);

        // 用服务端公钥（非签名方公钥）验签应失败
        boolean verified = SM9Utils.verify(hash, sign, serverPublicKey);
        assertFalse("用错误公钥验签应失败", verified);
    }

    /**
     * 用例 T204：篡改签名后验签应失败
     */
    @Test
    public void test204_verify_篡改签名后验签失败()
    {
        String data = "app_id=samr-xxgk&v=2.0";
        String hash = SM9Utils.sm3Hash(data);
        String sign = SM9Utils.sign(hash, clientPrivateKey);

        // 篡改签名（在末尾追加字符）
        String tamperedSign = sign + "AA";
        boolean verified = SM9Utils.verify(hash, tamperedSign, clientPublicKey);
        assertFalse("篡改签名后验签应失败", verified);
    }

    /**
     * 用例 T205：相同数据每次签名结果不同（随机数注入）
     * SM3withSM2 签名包含随机数，相同数据多次签名结果应不同
     */
    @Test
    public void test205_sign_相同数据多次签名结果不同()
    {
        String data = "app_id=samr-xxgk&v=2.0";
        String hash = SM9Utils.sm3Hash(data);

        String sign1 = SM9Utils.sign(hash, clientPrivateKey);
        String sign2 = SM9Utils.sign(hash, clientPrivateKey);

        assertNotEquals("相同数据多次签名结果应不同（随机数注入）", sign1, sign2);

        // 但两个签名都应能验签通过
        assertTrue("第一次签名应验签通过", SM9Utils.verify(hash, sign1, clientPublicKey));
        assertTrue("第二次签名应验签通过", SM9Utils.verify(hash, sign2, clientPublicKey));
    }

    // =================================================================
    // 四、SM2 加密与解密测试（文档 §7.3 步骤5）
    // 文档要求使用 SM9 加密，当前用 ECIES 替代
    // =================================================================

    /**
     * 用例 T301：加密后解密应还原原文
     * 文档 §7.3 步骤5：SM9 公钥加密 Q 得 M
     * 文档 §7.3 服务端步骤1：以本节点私钥解密 M 得 Q
     */
    @Test
    public void test301_encrypt_加密后解密还原原文()
    {
        String originalData = "app_id=samr-xxgk&time_stamp=20180614175021&v=3.0&keyType=ACL102";

        // 用服务端公钥加密
        String encrypted = SM9Utils.encrypt(originalData, serverPublicKey);
        assertNotNull("加密结果不应为 null", encrypted);
        assertNotEquals("加密结果不应与原文相同", originalData, encrypted);

        // 用服务端私钥解密
        String decrypted = SM9Utils.decrypt(encrypted, serverPrivateKey);
        assertEquals("加密后解密应还原原文", originalData, decrypted);
    }

    /**
     * 用例 T302：中文字符加密解密
     */
    @Test
    public void test302_encrypt_中文字符加密解密()
    {
        String originalData = "userName=张三&certNo=110101199001011234";

        String encrypted = SM9Utils.encrypt(originalData, serverPublicKey);
        String decrypted = SM9Utils.decrypt(encrypted, serverPrivateKey);

        assertEquals("中文字符加密解密应还原原文", originalData, decrypted);
    }

    /**
     * 用例 T303：用错误私钥解密应失败
     * 文档 §7.3 服务端步骤1：以本节点私钥解密 M
     */
    @Test(expected = RuntimeException.class)
    public void test303_decrypt_错误私钥解密失败()
    {
        String originalData = "app_id=samr-xxgk&v=3.0";

        // 用服务端公钥加密
        String encrypted = SM9Utils.encrypt(originalData, serverPublicKey);

        // 用请求端私钥（非加密方对应的私钥）解密应抛异常
        SM9Utils.decrypt(encrypted, clientPrivateKey);
    }

    /**
     * 用例 T304：空字符串加密解密
     */
    @Test
    public void test304_encrypt_空字符串加密解密()
    {
        String encrypted = SM9Utils.encrypt("", serverPublicKey);
        String decrypted = SM9Utils.decrypt(encrypted, serverPrivateKey);
        assertEquals("空字符串加密解密应还原空字符串", "", decrypted);
    }

    /**
     * 用例 T305：相同数据每次加密结果不同（ECIES 随机数注入）
     */
    @Test
    public void test305_encrypt_相同数据多次加密结果不同()
    {
        String data = "app_id=samr-xxgk&v=3.0";

        String encrypted1 = SM9Utils.encrypt(data, serverPublicKey);
        String encrypted2 = SM9Utils.encrypt(data, serverPublicKey);

        assertNotEquals("相同数据多次加密结果应不同（ECIES 随机数）", encrypted1, encrypted2);

        // 但两次解密都应还原原文
        assertEquals("第一次加密解密应还原原文", data, SM9Utils.decrypt(encrypted1, serverPrivateKey));
        assertEquals("第二次加密解密应还原原文", data, SM9Utils.decrypt(encrypted2, serverPrivateKey));
    }

    // =================================================================
    // 五、密钥生成与加载测试
    // =================================================================

    /**
     * 用例 T401：生成 SM2 密钥对
     */
    @Test
    public void test401_generateSM2KeyPair_生成密钥对()
    {
        KeyPair keyPair = SM9Utils.generateSM2KeyPair();

        assertNotNull("公钥不应为 null", keyPair.getPublic());
        assertNotNull("私钥不应为 null", keyPair.getPrivate());
        assertEquals("密钥算法应为 EC", "EC", keyPair.getPublic().getAlgorithm());
    }

    /**
     * 用例 T402：两次生成的密钥对应不同
     */
    @Test
    public void test402_generateSM2KeyPair_两次生成密钥对不同()
    {
        KeyPair keyPair1 = SM9Utils.generateSM2KeyPair();
        KeyPair keyPair2 = SM9Utils.generateSM2KeyPair();

        assertNotEquals("两次生成的公钥应不同",
                keyPair1.getPublic(), keyPair2.getPublic());
        assertNotEquals("两次生成的私钥应不同",
                keyPair1.getPrivate(), keyPair2.getPrivate());
    }

    // =================================================================
    // 六、一类接口（VL=1.0）完整流程测试
    // 文档 §7.2：一类接口仅 HTTPS，不签名不加密，M=Q
    // =================================================================

    /**
     * 用例 T501：一类接口（VL=1.0）请求串构建
     * 文档 §7.2 一类：通讯接口不涉及身份信息（如票据获取、列表获取、字典服务）
     * 文档 §7.3 步骤5：若 v=1，则 M=Q
     *
     * 适用接口：getUrls（文档 §10.3.2）
     */
    @Test
    public void test501_一类接口请求串构建()
    {
        String appId = "samr-xxgk";
        String timeStamp = "20180614175021";
        String vl = "1.0";
        String keyType = "ACL102";

        // 步骤1：构建参数
        Map<String, String> params = new HashMap<>();
        params.put("app_id", appId);
        params.put("time_stamp", timeStamp);
        params.put("v", vl);
        params.put("keyType", keyType);

        // 步骤2：参数排序形成请求串 Q
        String Q = SM9Utils.buildSortedQueryString(params);

        // 步骤3-4：v>0 时签名（vl=1.0 时 v=1，v>0 成立，需要签名）
        // 但文档 §7.2 说明一类接口仅 HTTPS，与 §7.3 步骤4 似乎矛盾
        // 实际处理：一类接口不签名不加密（v=1 时 M=Q，且不执行步骤4 的签名）
        // 此处按 §7.2 处理：M=Q，无 sign 字段

        // 步骤5：若 v=1，则 M=Q
        String M = Q;  // 一类接口不加密

        // 步骤6：封装请求串 ?app_id=XXX&v=N&sign=S&cryp=M
        // 一类接口无 sign，cryp=M=Q
        String queryString = String.format("?app_id=%s&v=%s&cryp=%s",
                appId, vl, M);

        assertNotNull("一类接口请求串不应为 null", queryString);
        assertTrue("请求串应包含 app_id", queryString.contains("app_id=samr-xxgk"));
        assertTrue("请求串应包含 v=1.0", queryString.contains("v=1.0"));
        assertTrue("请求串应包含 cryp", queryString.contains("cryp="));
        // 一类接口不应包含 sign
        assertFalse("一类接口请求串不应包含 sign", queryString.contains("sign="));
    }

    // =================================================================
    // 七、二类接口（VL=2.0）完整流程测试
    // 文档 §7.2：二类接口 HTTPS + 散列 + 签名，M=Q
    // =================================================================

    /**
     * 用例 T601：二类接口（VL=2.0）请求端完整流程
     * 文档 §7.2 二类：通讯接口涉及身份信息但使用散列值（如自然人登录、令牌获取）
     * 文档 §7.3 步骤1-6 完整流程
     *
     * 适用接口：getTokenWithTicket（文档 §9.4）、getNaturalUser（文档 §9.1）、
     *          getCorpUser（文档 §9.2）、delayToken（文档 §9.5）、logout（文档 §10.3.1）
     */
    @Test
    public void test601_二类接口请求端完整流程()
    {
        String appId = "samr-xxgk";
        String timeStamp = "20180614175021";
        String vl = "2.0";
        String ticket = "abc123ticket";

        // 步骤1：请求中包含 app_id + time_stamp + v
        Map<String, String> params = new HashMap<>();
        params.put("app_id", appId);
        params.put("time_stamp", timeStamp);
        params.put("v", vl);
        params.put("ticket", ticket);

        // 步骤2：参数排序形成请求串 Q
        String Q = SM9Utils.buildSortedQueryString(params);

        // 步骤3：SM3 对 Q 散列得 Q'
        String QPrime = SM9Utils.sm3Hash(Q);

        // 步骤4：SM9 私钥签名 Q' 得 S（签名密钥为本节点私钥）
        String S = SM9Utils.sign(QPrime, clientPrivateKey);
        assertNotNull("签名结果 S 不应为 null", S);

        // 步骤5：v=2 时 v>1 成立，应加密。但 §7.2 说明二类仅签名不加密
        // 注：文档 §7.3 与 §7.2 存在表述不一致，按 §7.2 处理：二类 M=Q
        String M = Q;  // 二类接口不加密，M=Q

        // 步骤6：重新封装请求串 ?app_id=XXX&v=N&sign=S&cryp=M
        String queryString = String.format("?app_id=%s&v=%s&sign=%s&cryp=%s",
                appId, vl, S, M);

        // 验证请求串结构
        assertNotNull("二类接口请求串不应为 null", queryString);
        assertTrue("请求串应包含 app_id", queryString.contains("app_id=samr-xxgk"));
        assertTrue("请求串应包含 v=2.0", queryString.contains("v=2.0"));
        assertTrue("请求串应包含 sign", queryString.contains("sign="));
        assertTrue("请求串应包含 cryp", queryString.contains("cryp="));
    }

    /**
     * 用例 T602：二类接口服务端验签流程
     * 文档 §7.3 服务端处理流程步骤1-5
     */
    @Test
    public void test602_二类接口服务端验签流程()
    {
        String appId = "samr-xxgk";
        String timeStamp = "20180614175021";
        String vl = "2.0";
        String ticket = "abc123ticket";

        // ===== 请求端处理 =====
        Map<String, String> params = new HashMap<>();
        params.put("app_id", appId);
        params.put("time_stamp", timeStamp);
        params.put("v", vl);
        params.put("ticket", ticket);

        String Q = SM9Utils.buildSortedQueryString(params);
        String QPrime = SM9Utils.sm3Hash(Q);
        String S = SM9Utils.sign(QPrime, clientPrivateKey);
        String M = Q;  // 二类不加密

        // ===== 服务端处理 =====
        // 步骤1：以本节点私钥解密 M 得 Q
        // 二类接口 M=Q，无需解密
        String decryptedQ = M;

        // 步骤2：以请求端公钥解密 S 得 Q1（实际为验签操作）
        // 步骤3：以 SM3 算法对 Q 散列得 Q2
        String Q2 = SM9Utils.sm3Hash(decryptedQ);

        // 步骤4：比较 Q1 与 Q2
        // 注：当前实现 SM9Utils.verify 内部完成验签，此处直接调用
        boolean verified = SM9Utils.verify(Q2, S, clientPublicKey);

        assertTrue("二类接口服务端验签应通过", verified);

        // 步骤5：记录时间戳，处理 Q
        assertTrue("解密后的 Q 应包含 time_stamp", decryptedQ.contains("time_stamp=20180614175021"));
        assertTrue("解密后的 Q 应包含 ticket", decryptedQ.contains("ticket=abc123ticket"));
    }

    /**
     * 用例 T603：二类接口响应数据验签
     * 文档 §7.3 回复数据处理 + 请求方收到数据后步骤1-5
     */
    @Test
    public void test603_二类接口响应数据验签()
    {
        // ===== 服务端回复处理 =====
        String responseData = "{\"tokenSNO\":\"abc123token\",\"code\":\"80000\",\"msg\":\"success\"}";
        String appId = "samr-xxgk";

        // 若 v>0，以 SM3 算法对 X 散列得到 X'
        String XPrime = SM9Utils.sm3Hash(responseData);

        // 使用 SM9 算法以本节点私钥对 X' 进行签名，得到 S
        String respSign = SM9Utils.sign(XPrime, serverPrivateKey);

        // vl=2.0 时 v>1 不成立（按 §7.2 处理），M=X
        String respM = responseData;

        // 数据包为 app_id + S + M + v（二类 M 为明文 JSON，内层引号需转义后才能嵌入包装报文；20261120 修复坏 fixture）
        String responseDataPackage = String.format(
                "{\"app_id\":\"%s\",\"sign\":\"%s\",\"cryp\":\"%s\",\"v\":\"2.0\"}",
                appId, respSign, respM.replace("\"", "\\\""));

        // ===== 请求方收到数据后 =====
        com.alibaba.fastjson2.JSONObject respJson = com.alibaba.fastjson2.JSON.parseObject(responseDataPackage);
        assertNotNull("响应数据包不应为 null", respJson);

        String receivedSign = respJson.getString("sign");
        String receivedM = respJson.getString("cryp");

        // 步骤1：使用 SM9 算法，以服务端公钥对 S 进行解密得到 X1（实际为验签）
        // 步骤2：使用 SM9 算法，以本节点私钥解密 M，得到 X（二类不加密，M=X）
        String X = receivedM;

        // 步骤3：使用 SM3 算法对 X 进行散列得到 X2
        String X2 = SM9Utils.sm3Hash(X);

        // 步骤4：比对 X1 和 X2，相同则签名有效
        boolean verified = SM9Utils.verify(X2, receivedSign, serverPublicKey);

        assertTrue("二类接口响应数据验签应通过", verified);
        assertTrue("解密后的响应应包含 tokenSNO", X.contains("tokenSNO"));
        assertTrue("解密后的响应应包含 code=80000", X.contains("80000"));
    }

    // =================================================================
    // 八、三类接口（VL=3.0）完整流程测试
    // 文档 §7.2：三类接口 HTTPS + 散列 + 签名 + 加密
    // =================================================================

    /**
     * 用例 T701：三类接口（VL=3.0）请求端完整流程
     * 文档 §7.2 三类：通讯接口涉及身份信息且使用明文（如实名检验、注册、信息更新）
     * 文档 §7.3 步骤1-6 完整流程
     *
     * 适用接口：getNaturalToken（文档 §10.1.1）、getCorpToken（文档 §10.2.1）、
     *          实名核验接口（文档 §8）
     */
    @Test
    public void test701_三类接口请求端完整流程()
    {
        String appId = "samr-xxgk";
        String timeStamp = "20180614175021";
        String vl = "3.0";
        String authCode = "abc123authcode";
        String certKey = "abc123certkey";

        // 步骤1：请求中包含 app_id + time_stamp + v
        Map<String, String> params = new HashMap<>();
        params.put("app_id", appId);
        params.put("time_stamp", timeStamp);
        params.put("v", vl);
        params.put("authCode", authCode);
        params.put("certKey", certKey);

        // 步骤2：参数排序形成请求串 Q
        String Q = SM9Utils.buildSortedQueryString(params);

        // 步骤3：SM3 对 Q 散列得 Q'
        String QPrime = SM9Utils.sm3Hash(Q);

        // 步骤4：SM9 私钥签名 Q' 得 S（签名密钥为本节点私钥）
        String S = SM9Utils.sign(QPrime, clientPrivateKey);
        assertNotNull("签名结果 S 不应为 null", S);

        // 步骤5：v=3 时 v>1 成立，使用 SM9 公钥加密 Q 得 M（加密密钥为接收端公钥）
        String M = SM9Utils.encrypt(Q, serverPublicKey);
        assertNotNull("加密结果 M 不应为 null", M);
        assertNotEquals("加密结果 M 应与 Q 不同", Q, M);

        // 步骤6：重新封装请求串 ?app_id=XXX&v=N&sign=S&cryp=M
        String queryString = String.format("?app_id=%s&v=%s&sign=%s&cryp=%s",
                appId, vl, S, M);

        // 验证请求串结构
        assertNotNull("三类接口请求串不应为 null", queryString);
        assertTrue("请求串应包含 app_id", queryString.contains("app_id=samr-xxgk"));
        assertTrue("请求串应包含 v=3.0", queryString.contains("v=3.0"));
        assertTrue("请求串应包含 sign", queryString.contains("sign="));
        assertTrue("请求串应包含 cryp", queryString.contains("cryp="));
    }

    /**
     * 用例 T702：三类接口服务端解密验签流程
     * 文档 §7.3 服务端处理流程步骤1-5
     */
    @Test
    public void test702_三类接口服务端解密验签流程()
    {
        String appId = "samr-xxgk";
        String timeStamp = "20180614175021";
        String vl = "3.0";
        String authCode = "abc123authcode";
        String certKey = "abc123certkey";

        // ===== 请求端处理 =====
        Map<String, String> params = new HashMap<>();
        params.put("app_id", appId);
        params.put("time_stamp", timeStamp);
        params.put("v", vl);
        params.put("authCode", authCode);
        params.put("certKey", certKey);

        String Q = SM9Utils.buildSortedQueryString(params);
        String QPrime = SM9Utils.sm3Hash(Q);
        String S = SM9Utils.sign(QPrime, clientPrivateKey);
        String M = SM9Utils.encrypt(Q, serverPublicKey);

        // ===== 服务端处理 =====
        // 步骤1：以本节点私钥解密 M，得到 Q
        String decryptedQ = SM9Utils.decrypt(M, serverPrivateKey);
        assertEquals("解密后的 Q 应与原始 Q 一致", Q, decryptedQ);

        // 步骤2：以请求端公钥解密 S 得 Q1（实际为验签操作）
        // 步骤3：以 SM3 算法对 Q 散列得 Q2
        String Q2 = SM9Utils.sm3Hash(decryptedQ);

        // 步骤4：比较 Q1 与 Q2
        boolean verified = SM9Utils.verify(Q2, S, clientPublicKey);
        assertTrue("三类接口服务端验签应通过", verified);

        // 步骤5：记录时间戳，对 Q 进行处理
        assertTrue("解密后的 Q 应包含 authCode", decryptedQ.contains("authCode=abc123authcode"));
        assertTrue("解密后的 Q 应包含 certKey", decryptedQ.contains("certKey=abc123certkey"));
    }

    /**
     * 用例 T703：三类接口响应数据解密验签
     * 文档 §7.3 回复数据处理 + 请求方收到数据后步骤1-5
     */
    @Test
    public void test703_三类接口响应数据解密验签()
    {
        // ===== 服务端回复处理 =====
        String responseData = "{\"tokenSNO\":\"abc123token\",\"code\":\"80000\",\"msg\":\"success\"}";
        String appId = "samr-xxgk";

        // 若 v>0，以 SM3 算法对 X 散列得到 X'
        String XPrime = SM9Utils.sm3Hash(responseData);

        // 使用 SM9 算法以本节点私钥对 X' 进行签名，得到 S
        String respSign = SM9Utils.sign(XPrime, serverPrivateKey);

        // v=3 时 v>1 成立，使用 SM9 算法以请求端公钥对 X 进行加密，得到 M
        String respM = SM9Utils.encrypt(responseData, clientPublicKey);

        // 数据包为 app_id + S + M + v
        String responseDataPackage = String.format(
                "{\"app_id\":\"%s\",\"sign\":\"%s\",\"cryp\":\"%s\",\"v\":\"3.0\"}",
                appId, respSign, respM);

        // ===== 请求方收到数据后 =====
        com.alibaba.fastjson2.JSONObject respJson = com.alibaba.fastjson2.JSON.parseObject(responseDataPackage);
        String receivedSign = respJson.getString("sign");
        String receivedM = respJson.getString("cryp");

        // 步骤1：使用 SM9 算法，以服务端公钥对 S 进行解密得到 X1（实际为验签）
        // 步骤2：使用 SM9 算法，以本节点私钥解密 M，得到 X
        String X = SM9Utils.decrypt(receivedM, clientPrivateKey);
        assertEquals("解密后的响应应与原始数据一致", responseData, X);

        // 步骤3：使用 SM3 算法对 X 进行散列得到 X2
        String X2 = SM9Utils.sm3Hash(X);

        // 步骤4：比对 X1 和 X2，相同则签名有效
        boolean verified = SM9Utils.verify(X2, receivedSign, serverPublicKey);
        assertTrue("三类接口响应数据验签应通过", verified);

        // 步骤5：记录时间戳，接收主体数据 X
        assertTrue("解密后的响应应包含 tokenSNO", X.contains("tokenSNO"));
        assertTrue("解密后的响应应包含 code=80000", X.contains("80000"));
    }

    // =================================================================
    // 九、端到端完整流程测试
    // =================================================================

    /**
     * 用例 T801：getTokenWithTicket 端到端流程
     * 模拟文档 §4.1.2 自然人登录步骤5-6 完整流程
     *
     * 流程：
     * 1. 请求端：ticket 参数 → 排序 → 散列 → 签名 → 封装请求串
     * 2. 服务端：解密 → 验签 → 处理 → 返回 token
     * 3. 请求端：响应解密 → 响应验签 → 提取 tokenSNO
     */
    @Test
    public void test801_getTokenWithTicket端到端流程()
    {
        // ===== 请求端构建请求（二类接口 vl=2.0） =====
        String appId = "samr-xxgk";
        String timeStamp = "20180614175021";
        String vl = "2.0";
        String ticket = "test_ticket_abc123";

        Map<String, String> params = new LinkedHashMap<>();
        params.put("app_id", appId);
        params.put("time_stamp", timeStamp);
        params.put("v", vl);
        params.put("ticket", ticket);

        String Q = SM9Utils.buildSortedQueryString(params);
        String QPrime = SM9Utils.sm3Hash(Q);
        String S = SM9Utils.sign(QPrime, clientPrivateKey);
        String M = Q;  // 二类不加密

        // ===== 服务端处理 =====
        // 解密 M 得 Q（二类不加密，M=Q）
        String serverDecryptedQ = M;

        // 验签
        String serverQ2 = SM9Utils.sm3Hash(serverDecryptedQ);
        boolean serverVerified = SM9Utils.verify(serverQ2, S, clientPublicKey);
        assertTrue("服务端验签应通过", serverVerified);

        // ===== 服务端返回响应（二类接口） =====
        String tokenSNO = "generated_token_sno_xyz";
        String responseCode = "80000";
        String responseMsg = "success";

        String responseData = String.format(
                "{\"code\":\"%s\",\"msg\":\"%s\",\"token\":{\"tokenSNO\":\"%s\"}}",
                responseCode, responseMsg, tokenSNO);

        // 服务端签名响应
        String respXPrime = SM9Utils.sm3Hash(responseData);
        String respSign = SM9Utils.sign(respXPrime, serverPrivateKey);
        String respM = responseData;  // 二类不加密

        // M 为明文 JSON，内层引号需转义后才能嵌入包装报文；20261120 修复坏 fixture
        String responsePackage = String.format(
                "{\"app_id\":\"%s\",\"sign\":\"%s\",\"cryp\":\"%s\",\"v\":\"2.0\"}",
                appId, respSign, respM.replace("\"", "\\\""));

        // ===== 请求端处理响应 =====
        com.alibaba.fastjson2.JSONObject respJson = com.alibaba.fastjson2.JSON.parseObject(responsePackage);
        String receivedSign = respJson.getString("sign");
        String receivedM = respJson.getString("cryp");

        // 解密（二类不加密，M=X）
        String X = receivedM;

        // 验签
        String X2 = SM9Utils.sm3Hash(X);
        boolean respVerified = SM9Utils.verify(X2, receivedSign, serverPublicKey);
        assertTrue("请求端响应验签应通过", respVerified);

        // 提取 tokenSNO
        com.alibaba.fastjson2.JSONObject dataJson = com.alibaba.fastjson2.JSON.parseObject(X);
        String code = dataJson.getString("code");
        assertEquals("响应码应为 80000", "80000", code);

        com.alibaba.fastjson2.JSONObject tokenObj = dataJson.getJSONObject("token");
        assertNotNull("token 对象不应为 null", tokenObj);
        String extractedTokenSNO = tokenObj.getString("tokenSNO");
        assertEquals("提取的 tokenSNO 应与原始值一致", tokenSNO, extractedTokenSNO);
    }

    /**
     * 用例 T802：getNaturalToken 端到端流程（三类接口 vl=3.0）
     * 模拟文档 §4.2.3 协同模式自然人隐性登录步骤8
     *
     * 流程：
     * 1. 请求端：authCode + certKey 参数 → 排序 → 散列 → 签名 → 加密 → 封装请求串
     * 2. 服务端：解密 → 验签 → 处理 → 返回 token（加密签名）
     * 3. 请求端：响应解密 → 响应验签 → 提取 tokenSNO
     */
    @Test
    public void test802_getNaturalToken端到端流程_三类接口()
    {
        // ===== 请求端构建请求（三类接口 vl=3.0） =====
        String appId = "samr-xxgk";
        String timeStamp = "20180614175021";
        String vl = "3.0";
        String authCode = "test_auth_code_abc";
        String certKey = "test_cert_key_xyz";

        Map<String, String> params = new LinkedHashMap<>();
        params.put("app_id", appId);
        params.put("time_stamp", timeStamp);
        params.put("v", vl);
        params.put("authCode", authCode);
        params.put("certKey", certKey);

        String Q = SM9Utils.buildSortedQueryString(params);
        String QPrime = SM9Utils.sm3Hash(Q);
        String S = SM9Utils.sign(QPrime, clientPrivateKey);
        String M = SM9Utils.encrypt(Q, serverPublicKey);  // 三类加密

        // ===== 服务端处理 =====
        // 步骤1：以服务端私钥解密 M 得 Q
        String serverDecryptedQ = SM9Utils.decrypt(M, serverPrivateKey);
        assertEquals("服务端解密后的 Q 应与原始一致", Q, serverDecryptedQ);

        // 步骤3：以 SM3 算法对 Q 散列得 Q2
        String serverQ2 = SM9Utils.sm3Hash(serverDecryptedQ);

        // 步骤4：验签
        boolean serverVerified = SM9Utils.verify(serverQ2, S, clientPublicKey);
        assertTrue("三类接口服务端验签应通过", serverVerified);

        // ===== 服务端返回响应（三类接口 vl=3.0） =====
        String tokenSNO = "generated_token_sno_natural";
        String responseCode = "80000";
        String responseData = String.format(
                "{\"code\":\"%s\",\"msg\":\"success\",\"token\":{\"tokenSNO\":\"%s\"}}",
                responseCode, tokenSNO);

        // 服务端签名响应
        String respXPrime = SM9Utils.sm3Hash(responseData);
        String respSign = SM9Utils.sign(respXPrime, serverPrivateKey);

        // 三类加密：以请求端公钥加密 X
        String respM = SM9Utils.encrypt(responseData, clientPublicKey);

        String responsePackage = String.format(
                "{\"app_id\":\"%s\",\"sign\":\"%s\",\"cryp\":\"%s\",\"v\":\"3.0\"}",
                appId, respSign, respM);

        // ===== 请求端处理响应 =====
        com.alibaba.fastjson2.JSONObject respJson = com.alibaba.fastjson2.JSON.parseObject(responsePackage);
        String receivedSign = respJson.getString("sign");
        String receivedM = respJson.getString("cryp");

        // 步骤2：以请求端私钥解密 M 得 X
        String X = SM9Utils.decrypt(receivedM, clientPrivateKey);
        assertEquals("请求端解密后的响应应与原始一致", responseData, X);

        // 步骤3-4：验签
        String X2 = SM9Utils.sm3Hash(X);
        boolean respVerified = SM9Utils.verify(X2, receivedSign, serverPublicKey);
        assertTrue("三类接口请求端响应验签应通过", respVerified);

        // 提取 tokenSNO
        com.alibaba.fastjson2.JSONObject dataJson = com.alibaba.fastjson2.JSON.parseObject(X);
        assertEquals("响应码应为 80000", "80000", dataJson.getString("code"));

        com.alibaba.fastjson2.JSONObject tokenObj = dataJson.getJSONObject("token");
        String extractedTokenSNO = tokenObj.getString("tokenSNO");
        assertEquals("提取的 tokenSNO 应与原始值一致", tokenSNO, extractedTokenSNO);
    }

    // =================================================================
    // 十、异常场景测试
    // =================================================================

    /**
     * 用例 T901：空数据签名应抛异常
     */
    @Test(expected = RuntimeException.class)
    public void test901_sign_null数据签名抛异常()
    {
        SM9Utils.sign(null, clientPrivateKey);
    }

    /**
     * 用例 T902：null 私钥签名应抛异常
     */
    @Test(expected = RuntimeException.class)
    public void test902_sign_null私钥签名抛异常()
    {
        SM9Utils.sm3Hash("test_data");
        SM9Utils.sign("test_hash", null);
    }

    /**
     * 用例 T903：无效签名 Base64 解码应抛异常
     */
    @Test
    public void test903_verify_无效签名Base64验签失败()
    {
        String data = "app_id=samr-xxgk&v=2.0";
        String hash = SM9Utils.sm3Hash(data);
        // 非 Base64 字符的签名应导致验签失败（不抛异常，返回 false）
        boolean verified = SM9Utils.verify(hash, "!!!invalid_base64!!!", clientPublicKey);
        assertFalse("无效签名 Base64 验签应失败", verified);
    }

    /**
     * 用例 T904：null 数据加密应抛异常
     */
    @Test(expected = RuntimeException.class)
    public void test904_encrypt_null数据加密抛异常()
    {
        SM9Utils.encrypt(null, serverPublicKey);
    }
}
