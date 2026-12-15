package com.samr.xxgk.utils;

import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.crypto.Cipher;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.Map;

/**
 * 国密算法工具类（基于 SM2/SM3 实现的过渡包装）
 *
 * 命名说明：本类名为 SM9Utils 是历史遗留，实际实现并非真正的 SM9 IBC 标识密码算法。
 * SM9 是基于双线性对的标识密码算法，本类当前用以下算法替代：
 * - SM3：密码散列算法（用于散列计算，符合文档要求）
 * - SM2：椭圆曲线公钥密码算法（用于签名和加密，文档要求为 SM9，本类用 SM3withSM2 + ECIES 替代）
 *
 * 1. 引入官方 iam-sdk，由 SDK 内部实现真正的 SM9 IBC 加解密和签名
 * 2. 接入散列因子服务（文档 §7.2 二类以上接口要求"调用国家平台下发的散列因子函数"）
 * 3. 接入 SM4 业务数据加解密（文档 §7.4 ClientEncryUtil.encryptSM4/decryptSM4，使用 access_secret）
 * 4. 引入 SDK 后本类应归档或删除，由 SDK 客户端完成所有加解密操作
 *
 * 本工具类提供：
 * - SM3散列计算（符合文档要求）
 * - SM2签名生成与验证（SM3withSM2，待 SDK 替换为 SM9）
 * - SM2加密与解密（ECIES，待 SDK 替换为 SM9）
 * - 参数排序并形成请求串（文档 §7.3 步骤2：0~9、a~z、A~Z 排序）
 *
 * @author samr
 */
public class SM9Utils
{
    private static final Logger log = LoggerFactory.getLogger(SM9Utils.class);

    static
    {
        // 注册Bouncy Castle Provider
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null)
        {
            Security.addProvider(new BouncyCastleProvider());
        }
    }

    /**
     * SM3散列算法
     * 对应亚信SDK安全要求：参数排序后形成请求串Q，SM3对Q散列
     *
     * @param data 待散列的数据
     * @return 散列值（十六进制字符串）
     */
    public static String sm3Hash(String data)
    {
        try
        {
            MessageDigest digest = MessageDigest.getInstance("SM3", BouncyCastleProvider.PROVIDER_NAME);
            byte[] hash = digest.digest(data.getBytes(StandardCharsets.UTF_8));
            return bytesToHex(hash);
        }
        catch (NoSuchAlgorithmException e)
        {  //
            log.error("SM3散列计算失败", e);
            throw new RuntimeException("SM3散列计算失败：" + e.getMessage(), e);
        } catch (NoSuchProviderException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * SM3散列算法（返回字节数组）
     *
     * @param data 待散列的数据
     * @return 散列值（字节数组）
     */
    public static byte[] sm3HashBytes(String data)
    {
        try
        {
            MessageDigest digest = MessageDigest.getInstance("SM3", BouncyCastleProvider.PROVIDER_NAME);
            return digest.digest(data.getBytes(StandardCharsets.UTF_8));
        }
        catch (NoSuchAlgorithmException | NoSuchProviderException e)
        {  // 
            log.error("SM3散列计算失败", e);
            throw new RuntimeException("SM3散列计算失败：" + e.getMessage(), e);
        }
    }

    /**
     * 参数排序并形成请求串
     * 对应亚信SDK安全要求：参数排序 → 形成请求串Q
     *
     * @param params 参数键值对
     * @return 排序后的请求串
     */
    public static String buildSortedQueryString(Map<String, String> params)
    {
        StringBuilder sb = new StringBuilder();
        params.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry ->
                {
                    if (sb.length() > 0)
                    {
                        sb.append("&");
                    }
                    sb.append(entry.getKey()).append("=").append(entry.getValue());
                });
        return sb.toString();
    }

    /**
     * 生成SM2密钥对
     * 使用SM2曲线（sm2p256v1）
     *
     * @return KeyPair 密钥对
     */
    public static KeyPair generateSM2KeyPair()
    {
        try
        {
            KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("EC", BouncyCastleProvider.PROVIDER_NAME);
            keyPairGenerator.initialize(new ECGenParameterSpec("sm2p256v1"), new SecureRandom());
            return keyPairGenerator.generateKeyPair();
        }
        catch (Exception e)
        {
            log.error("生成SM2密钥对失败", e);
            throw new RuntimeException("生成SM2密钥对失败：" + e.getMessage(), e);
        }
    }

    /**
     * SM2签名（使用SM3withSM2算法）
     * 对应亚信SDK安全要求：SM9私钥签名Q` → S
     *
     * @param data 待签名的数据
     * @param privateKey 私钥
     * @return 签名值（Base64编码）
     */
    public static String sign(String data, PrivateKey privateKey)
    {
        try
        {
            Signature signature = Signature.getInstance("SM3withSM2", BouncyCastleProvider.PROVIDER_NAME);
            signature.initSign(privateKey, new SecureRandom());
            signature.update(data.getBytes(StandardCharsets.UTF_8));
            byte[] signBytes = signature.sign();
            return Base64.getEncoder().encodeToString(signBytes);
        }
        catch (Exception e)
        {
            log.error("SM2签名失败", e);
            throw new RuntimeException("SM2签名失败：" + e.getMessage(), e);
        }
    }

    /**
     * SM2验签
     * 对应亚信SDK安全要求：SM9公钥解密S → Q1，SM3对Q散列 → Q2，比对Q1与Q2
     *
     * @param data 原始数据
     * @param signBase64 签名值（Base64编码）
     * @param publicKey 公钥
     * @return 验签是否通过
     */
    public static boolean verify(String data, String signBase64, PublicKey publicKey)
    {
        try
        {
            Signature signature = Signature.getInstance("SM3withSM2", BouncyCastleProvider.PROVIDER_NAME);
            signature.initVerify(publicKey);
            signature.update(data.getBytes(StandardCharsets.UTF_8));
            byte[] signBytes = Base64.getDecoder().decode(signBase64);
            return signature.verify(signBytes);
        }
        catch (Exception e)
        {
            log.error("SM2验签失败", e);
            return false;
        }
    }

    /**
     * SM2加密（使用ECIES算法）
     * 对应亚信SDK安全要求：SM9公钥加密Q → M
     *
     * @param data 待加密的数据
     * @param publicKey 公钥
     * @return 加密后的数据（Base64编码）
     */
    public static String encrypt(String data, PublicKey publicKey)
    {
        try
        {
            Cipher cipher = Cipher.getInstance("ECIES", BouncyCastleProvider.PROVIDER_NAME);
            cipher.init(Cipher.ENCRYPT_MODE, publicKey, new SecureRandom());
            byte[] encryptedBytes = cipher.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(encryptedBytes);
        }
        catch (Exception e)
        {
            log.error("SM2加密失败", e);
            throw new RuntimeException("SM2加密失败：" + e.getMessage(), e);
        }
    }

    /**
     * SM2解密（使用ECIES算法）
     * 对应亚信SDK安全要求：SM9私钥解密M → Q
     *
     * @param encryptedBase64 加密后的数据（Base64编码）
     * @param privateKey 私钥
     * @return 解密后的数据
     */
    public static String decrypt(String encryptedBase64, PrivateKey privateKey)
    {
        try
        {
            Cipher cipher = Cipher.getInstance("ECIES", BouncyCastleProvider.PROVIDER_NAME);
            cipher.init(Cipher.DECRYPT_MODE, privateKey);
            byte[] decryptedBytes = cipher.doFinal(Base64.getDecoder().decode(encryptedBase64));
            return new String(decryptedBytes, StandardCharsets.UTF_8);
        }
        catch (Exception e)
        {
            log.error("SM2解密失败", e);
            throw new RuntimeException("SM2解密失败：" + e.getMessage(), e);
        }
    }

    /**
     * 从文件加载私钥
     *
     * @param keyPath 私钥文件路径
     * @return PrivateKey对象
     */
    public static PrivateKey loadPrivateKey(String keyPath)
    {
        try
        {
            File keyFile = new File(keyPath);
            if (!keyFile.exists())
            {
                throw new RuntimeException("私钥文件不存在：" + keyPath);
            }

            KeyFactory keyFactory = KeyFactory.getInstance("EC", BouncyCastleProvider.PROVIDER_NAME);
            PKCS8EncodedKeySpec keySpec = new PKCS8EncodedKeySpec(
                    java.nio.file.Files.readAllBytes(keyFile.toPath()));
            return keyFactory.generatePrivate(keySpec);
        }
        catch (Exception e)
        {
            log.error("加载私钥失败，路径：{}", keyPath, e);
            throw new RuntimeException("加载私钥失败：" + e.getMessage(), e);
        }
    }

    /**
     * 从文件加载公钥
     *
     * @param keyPath 公钥文件路径
     * @return PublicKey对象
     */
    public static PublicKey loadPublicKey(String keyPath)
    {
        try
        {
            File keyFile = new File(keyPath);
            if (!keyFile.exists())
            {
                throw new RuntimeException("公钥文件不存在：" + keyPath);
            }

            KeyFactory keyFactory = KeyFactory.getInstance("EC", BouncyCastleProvider.PROVIDER_NAME);
            X509EncodedKeySpec keySpec = new X509EncodedKeySpec(
                    java.nio.file.Files.readAllBytes(keyFile.toPath()));
            return keyFactory.generatePublic(keySpec);
        }
        catch (Exception e)
        {
            log.error("加载公钥失败，路径：{}", keyPath, e);
            throw new RuntimeException("加载公钥失败：" + e.getMessage(), e);
        }
    }

    /**
     * 保存私钥到文件
     *
     * @param privateKey 私钥
     * @param keyPath 保存路径
     */
    public static void savePrivateKey(PrivateKey privateKey, String keyPath)
    {
        try
        {
            File keyFile = new File(keyPath);
            keyFile.getParentFile().mkdirs();
            java.nio.file.Files.write(keyFile.toPath(), privateKey.getEncoded());
            log.info("保存私钥成功，路径：{}", keyPath);
        }
        catch (IOException e)
        {
            log.error("保存私钥失败，路径：{}", keyPath, e);
            throw new RuntimeException("保存私钥失败：" + e.getMessage(), e);
        }
    }

    /**
     * 保存公钥到文件
     *
     * @param publicKey 公钥
     * @param keyPath 保存路径
     */
    public static void savePublicKey(PublicKey publicKey, String keyPath)
    {
        try
        {
            File keyFile = new File(keyPath);
            keyFile.getParentFile().mkdirs();
            java.nio.file.Files.write(keyFile.toPath(), publicKey.getEncoded());
            log.info("保存公钥成功，路径：{}", keyPath);
        }
        catch (IOException e)
        {
            log.error("保存公钥失败，路径：{}", keyPath, e);
            throw new RuntimeException("保存公钥失败：" + e.getMessage(), e);
        }
    }

    /**
     * 字节数组转十六进制字符串
     */
    private static String bytesToHex(byte[] bytes)
    {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes)
        {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    public static KeyPair generateSM9KeyPair() {
        try
        {
            KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("EC", BouncyCastleProvider.PROVIDER_NAME);
            keyPairGenerator.initialize(new ECGenParameterSpec("sm2p256v1"), new SecureRandom());
            return keyPairGenerator.generateKeyPair();
        }
        catch (Exception e)
        {
            log.error("生成SM2密钥对失败", e);
            throw new RuntimeException("生成SM2密钥对失败：" + e.getMessage(), e);
        }
    }
}
