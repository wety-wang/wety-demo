package com.wety.demo.common.util;

import com.wety.demo.common.exception.CustomException;
import org.apache.commons.lang3.StringUtils;
import org.bouncycastle.asn1.gm.GMNamedCurves;
import org.bouncycastle.asn1.x9.X9ECParameters;
import org.bouncycastle.crypto.AsymmetricCipherKeyPair;
import org.bouncycastle.crypto.engines.SM2Engine;
import org.bouncycastle.crypto.generators.ECKeyPairGenerator;
import org.bouncycastle.crypto.params.ECDomainParameters;
import org.bouncycastle.crypto.params.ECKeyGenerationParameters;
import org.bouncycastle.crypto.params.ECPrivateKeyParameters;
import org.bouncycastle.crypto.params.ECPublicKeyParameters;
import org.bouncycastle.crypto.params.ParametersWithRandom;
import org.bouncycastle.math.ec.ECPoint;
import org.bouncycastle.util.BigIntegers;
import org.bouncycastle.util.encoders.Hex;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;

/**
 * 基于 BouncyCastle 原生实现的国密 SM2 加解密工具类（C1C2C3 模式）。
 *
 * <p>兼容前端 {@code sm-crypto}（{@code cipherMode = 0}）无前导 {@code 04} 的十六进制密文格式，
 * 同时支持由 Spring 配置注入动态公私钥。</p>
 *
 * @author wety
 */
public class SM2Utils {

    /** 默认开发公钥（非压缩点，带 04 前缀）。 */
    public static final String PUBLIC_KEY = "0496801ca6cbe79ab75dc0a396e19d90cbaa248e1c1c990c49fce2912a73c0308862323dea0f96f3a8b4e5c19270a4c52242db5dbff9d1df593998ec442ec2b0a6";

    /** 默认开发私钥（64 位十六进制标量）。 */
    public static final String PRIVATE_KEY = "84b748bc6ce1c6550e15da829296f15bf83121677cf18e1eee0c0993415196da";

    private static final String UNCOMPRESSED_POINT_PREFIX = "04";
    private static final int UNCOMPRESSED_POINT_HEX_LENGTH = 130;
    private static final int MIN_PREFIXED_CIPHER_HEX_LENGTH = 196;

    private static final X9ECParameters SM2_EC_PARAMETERS = GMNamedCurves.getByName("sm2p256v1");
    private static final ECDomainParameters EC_DOMAIN_PARAMETERS = new ECDomainParameters(
            SM2_EC_PARAMETERS.getCurve(),
            SM2_EC_PARAMETERS.getG(),
            SM2_EC_PARAMETERS.getN(),
            SM2_EC_PARAMETERS.getH()
    );
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private static volatile String activePublicKey = PUBLIC_KEY;
    private static volatile String activePrivateKey = PRIVATE_KEY;

    private SM2Utils() {
    }

    /**
     * SM2 密钥对载体。
     *
     * @param publicKey  非压缩十六进制公钥（带 04 前缀）
     * @param privateKey 十六进制私钥（32 字节 64 字符）
     */
    public record Sm2KeyPair(String publicKey, String privateKey) {
    }

    /**
     * 由配置组件在启动时注入 SM2 公私钥。
     *
     * @param publicKey  公钥十六进制字符串
     * @param privateKey 私钥十六进制字符串
     */
    public static void configureKeys(String publicKey, String privateKey) {
        if (StringUtils.isNotBlank(publicKey)) {
            activePublicKey = normalizePublicKey(publicKey);
        }
        if (StringUtils.isNotBlank(privateKey)) {
            activePrivateKey = privateKey.trim();
        }
    }

    /**
     * 获取当前生效的 SM2 公钥（带 04 前缀）。
     *
     * @return 公钥十六进制字符串
     */
    public static String getPublicKey() {
        return activePublicKey;
    }

    /**
     * 生成一对新的 SM2 公私钥。
     *
     * @return 密钥对
     */
    public static Sm2KeyPair generateKeyPair() {
        ECKeyPairGenerator generator = new ECKeyPairGenerator();
        generator.init(new ECKeyGenerationParameters(EC_DOMAIN_PARAMETERS, SECURE_RANDOM));
        AsymmetricCipherKeyPair keyPair = generator.generateKeyPair();
        ECPrivateKeyParameters privateParams = (ECPrivateKeyParameters) keyPair.getPrivate();
        ECPublicKeyParameters publicParams = (ECPublicKeyParameters) keyPair.getPublic();
        String privateHex = Hex.toHexString(BigIntegers.asUnsignedByteArray(32, privateParams.getD()));
        String publicHex = Hex.toHexString(publicParams.getQ().getEncoded(false));
        return new Sm2KeyPair(publicHex, privateHex);
    }

    /**
     * 使用当前配置私钥解密 SM2 密文（兼容带或不带 04 前缀的 C1C2C3 密文）。
     *
     * @param cipherData 密文十六进制字符串
     * @return 解密后的 UTF-8 明文
     */
    public static String decrypt(String cipherData) {
        return decrypt(cipherData, activePrivateKey);
    }

    /**
     * 使用指定私钥解密 SM2 密文（兼容带或不带 04 前缀的 C1C2C3 密文）。
     *
     * @param cipherData    密文十六进制字符串
     * @param privateKeyHex 私钥十六进制字符串
     * @return 解密后的 UTF-8 明文
     */
    public static String decrypt(String cipherData, String privateKeyHex) {
        if (StringUtils.isBlank(cipherData)) {
            throw new CustomException("SM2解密失败: 密文不能为空");
        }
        if (StringUtils.isBlank(privateKeyHex)) {
            throw new CustomException("SM2解密失败: 私钥未配置");
        }
        try {
            String normalizedCipher = normalizeCipherHex(cipherData);
            byte[] cipherBytes = Hex.decode(normalizedCipher);
            BigInteger d = new BigInteger(privateKeyHex.trim(), 16);
            ECPrivateKeyParameters privateKeyParameters = new ECPrivateKeyParameters(d, EC_DOMAIN_PARAMETERS);

            SM2Engine engine = new SM2Engine(SM2Engine.Mode.C1C2C3);
            engine.init(false, privateKeyParameters);
            byte[] plainBytes = engine.processBlock(cipherBytes, 0, cipherBytes.length);
            return new String(plainBytes, StandardCharsets.UTF_8);
        } catch (CustomException ex) {
            throw ex;
        } catch (Exception e) {
            throw new CustomException("SM2解密失败", e);
        }
    }

    /**
     * 使用当前配置公钥加密明文，输出与前端 {@code sm-crypto}（cipherMode=0）一致的无 04 前缀 C1C2C3 十六进制密文。
     *
     * @param plaintext 明文
     * @return 十六进制密文（无 04 前缀）
     */
    public static String encrypt(String plaintext) {
        return encrypt(plaintext, activePublicKey);
    }

    /**
     * 使用指定公钥加密明文，输出无 04 前缀的 C1C2C3 十六进制密文。
     *
     * @param plaintext    明文
     * @param publicKeyHex 公钥十六进制字符串
     * @return 十六进制密文（无 04 前缀）
     */
    public static String encrypt(String plaintext, String publicKeyHex) {
        if (StringUtils.isEmpty(plaintext)) {
            throw new CustomException("SM2加密失败: 明文不能为空");
        }
        if (StringUtils.isBlank(publicKeyHex)) {
            throw new CustomException("SM2加密失败: 公钥未配置");
        }
        try {
            String normalizedPubKey = normalizePublicKey(publicKeyHex);
            ECPoint pubPoint = EC_DOMAIN_PARAMETERS.getCurve().decodePoint(Hex.decode(normalizedPubKey));
            ECPublicKeyParameters publicKeyParameters = new ECPublicKeyParameters(pubPoint, EC_DOMAIN_PARAMETERS);

            SM2Engine engine = new SM2Engine(SM2Engine.Mode.C1C2C3);
            engine.init(true, new ParametersWithRandom(publicKeyParameters, SECURE_RANDOM));
            byte[] plainBytes = plaintext.getBytes(StandardCharsets.UTF_8);
            byte[] cipherBytes = engine.processBlock(plainBytes, 0, plainBytes.length);
            String hex = Hex.toHexString(cipherBytes);
            // 去掉 BouncyCastle 默认输出的 04 非压缩点前缀，与前端 sm-crypto (cipherMode=0) 保持一致
            if (hex.startsWith(UNCOMPRESSED_POINT_PREFIX)) {
                return hex.substring(UNCOMPRESSED_POINT_PREFIX.length());
            }
            return hex;
        } catch (CustomException ex) {
            throw ex;
        } catch (Exception e) {
            throw new CustomException("SM2加密失败", e);
        }
    }

    private static String normalizePublicKey(String publicKeyHex) {
        String trimmed = publicKeyHex.trim();
        if (trimmed.length() == 128) {
            return UNCOMPRESSED_POINT_PREFIX + trimmed;
        }
        return trimmed;
    }

    /**
     * 规范化密文为带 04 前缀的十六进制字符串，并兼容 C1 坐标首字节恰好为 0x04 的无前缀密文。
     */
    private static String normalizeCipherHex(String cipherData) {
        String trimmed = cipherData.trim();
        if (!trimmed.regionMatches(true, 0, UNCOMPRESSED_POINT_PREFIX, 0, 2)) {
            return UNCOMPRESSED_POINT_PREFIX + trimmed;
        }
        // 若以 04 开头，先验证前 65 字节是否为合法的非压缩椭圆曲线点；否则按无前缀密文自动补 04
        if (trimmed.length() >= MIN_PREFIXED_CIPHER_HEX_LENGTH && isValidUncompressedPoint(trimmed.substring(0, UNCOMPRESSED_POINT_HEX_LENGTH))) {
            return trimmed;
        }
        return UNCOMPRESSED_POINT_PREFIX + trimmed;
    }

    private static boolean isValidUncompressedPoint(String pointHex) {
        try {
            ECPoint point = EC_DOMAIN_PARAMETERS.getCurve().decodePoint(Hex.decode(pointHex));
            return point != null && !point.isInfinity() && point.isValid();
        } catch (Exception ignored) {
            return false;
        }
    }
}
