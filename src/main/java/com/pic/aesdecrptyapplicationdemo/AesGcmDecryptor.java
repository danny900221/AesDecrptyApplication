package com.pic.aesdecrptyapplicationdemo;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * AES-128-GCM 解密工具
 */
public class AesGcmDecryptor {

    private final SecretKey secretKey;
    private final String transformation;
    private final int ivLength;
    private final int gcmTagLengthBits;

    public AesGcmDecryptor(SecretKey secretKey, String transformation, int ivLength, int gcmTagLengthBits) {
        this.secretKey = secretKey;
        this.transformation = transformation;
        this.ivLength = ivLength;
        this.gcmTagLengthBits = gcmTagLengthBits;
    }

    /**
     * 解密 AES-128-GCM 加密的 Base64 密文
     *
     * @param encryptedBase64 Base64 編碼的密文 (IV + ciphertext + tag)
     * @return 解密後的明文
     * @throws DecryptException 解密失敗時拋出
     */
    public String decrypt(String encryptedBase64) throws DecryptException {
        if (encryptedBase64 == null || encryptedBase64.trim().isEmpty()) {
            return encryptedBase64;
        }

        try {
            byte[] decoded = Base64.getDecoder().decode(encryptedBase64.trim());

            int minLength = ivLength + 1 + (gcmTagLengthBits / 8);
            if (decoded.length < minLength) {
                throw new IllegalArgumentException(
                        String.format("密文長度不足，最小需要 %d bytes，實際: %d bytes", minLength, decoded.length));
            }

            ByteBuffer buffer = ByteBuffer.wrap(decoded);
            byte[] iv = new byte[ivLength];
            buffer.get(iv);
            byte[] encryptedBytes = new byte[buffer.remaining()];
            buffer.get(encryptedBytes);

            Cipher cipher = Cipher.getInstance(transformation);
            GCMParameterSpec spec = new GCMParameterSpec(gcmTagLengthBits, iv);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, spec);

            byte[] decryptedBytes = cipher.doFinal(encryptedBytes);
            return new String(decryptedBytes, StandardCharsets.UTF_8);

        } catch (javax.crypto.AEADBadTagException e) {
            throw new DecryptException("資料完整性驗證失敗！資料可能已被竄改或金鑰不正確", e);
        } catch (IllegalArgumentException e) {
            throw new DecryptException("密文格式錯誤: " + e.getMessage(), e);
        } catch (Exception e) {
            throw new DecryptException("解密失敗: " + e.getMessage(), e);
        }
    }

    /**
     * 解密例外
     */
    public static class DecryptException extends Exception {
        public DecryptException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}

