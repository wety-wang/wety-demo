package com.wety.demo.common.util;

import com.wety.demo.common.exception.CustomException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link SM2Utils} 单元测试。
 *
 * <p>验证在 JDK 21 环境下通过 BouncyCastle 原生引擎执行 SM2 加密与解密的往返一致性、
 * {@code sm-crypto} 格式兼容性、密文篡改检测与密钥对生成。</p>
 */
class SM2UtilsTest {

    /**
     * 验证普通密码明文经 SM2 加密后再解密可准确还原，且密文符合 sm-crypto 无 04 前缀格式。
     */
    @Test
    void encryptAndDecrypt_shouldRoundTripAsciiPlaintext() {
        String plaintext = "Demo@2026#Test";

        String cipherText = SM2Utils.encrypt(plaintext);
        assertNotNull(cipherText);
        assertFalse(cipherText.isEmpty());
        assertNotEquals(plaintext, cipherText);
        // C1(128) + C2(14*2=28) + C3(64) = 220 hex chars
        assertEquals(220, cipherText.length());

        String decrypted = SM2Utils.decrypt(cipherText);
        assertEquals(plaintext, decrypted);
    }

    /**
     * 验证包含中文及特殊字符的明文在多次 SM2 加密后均能正确解密还原。
     */
    @Test
    void encryptAndDecrypt_shouldRoundTripUnicodePlaintextAcrossMultipleEncryptions() {
        String plaintext = "测试明文_SM2!2026";

        String firstCipher = SM2Utils.encrypt(plaintext);
        String secondCipher = SM2Utils.encrypt(plaintext);
        assertNotNull(firstCipher);
        assertNotNull(secondCipher);
        assertNotEquals(firstCipher, secondCipher);

        assertEquals(plaintext, SM2Utils.decrypt(firstCipher));
        assertEquals(plaintext, SM2Utils.decrypt(secondCipher));
    }

    /**
     * 验证同时兼容带 04 前缀和不带 04 前缀的 C1C2C3 密文解密。
     */
    @Test
    void decrypt_shouldSupportBothPrefixedAndUnprefixedSmCryptoCiphertext() {
        String plaintext = "admin123";
        String unprefixedCipher = SM2Utils.encrypt(plaintext);
        String prefixedCipher = "04" + unprefixedCipher;

        assertEquals(plaintext, SM2Utils.decrypt(unprefixedCipher));
        assertEquals(plaintext, SM2Utils.decrypt(prefixedCipher));
    }

    /**
     * 验证密文被篡改时解密必须抛出 CustomException。
     */
    @Test
    void decrypt_shouldThrowWhenCiphertextTampered() {
        String cipher = SM2Utils.encrypt("SecretPassword!1");
        char lastChar = cipher.charAt(cipher.length() - 1);
        char flipped = lastChar == '0' ? '1' : '0';
        String tampered = cipher.substring(0, cipher.length() - 1) + flipped;

        assertThrows(CustomException.class, () -> SM2Utils.decrypt(tampered));
    }

    /**
     * 验证生成的 SM2 密钥对可用于加解密往返且格式符合规范。
     */
    @Test
    void generateKeyPair_shouldProduceValidKeyPairForEncryptAndDecrypt() {
        SM2Utils.Sm2KeyPair keyPair = SM2Utils.generateKeyPair();
        assertNotNull(keyPair);
        assertTrue(keyPair.publicKey().startsWith("04"));
        assertEquals(130, keyPair.publicKey().length());
        assertEquals(64, keyPair.privateKey().length());

        String plaintext = "NewKeyPair@2026";
        String cipher = SM2Utils.encrypt(plaintext, keyPair.publicKey());
        assertEquals(plaintext, SM2Utils.decrypt(cipher, keyPair.privateKey()));
    }
}
