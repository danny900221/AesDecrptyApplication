package com.pic.aesdecrptyapplicationdemo;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.beans.factory.annotation.Value;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;

/**
 * 密碼學配置管理器
 * 從 crypto.properties 讀取單一金鑰和加密參數
 */
@Configuration
@PropertySource("classpath:crypto.properties")
public class CryptoConfig {

    @Value("${crypto.aes.key}")
    private String keyBase64;

    @Value("${crypto.transformation:AES/GCM/NoPadding}")
    private String transformation;

    @Value("${crypto.key.size:128}")
    private int keySize;

    @Value("${crypto.iv.length:12}")
    private int ivLength;

    @Value("${crypto.gcm.tag.length:128}")
    private int gcmTagLength;

    @Bean
    public SecretKey aesKey() {
        if (keyBase64 == null || keyBase64.trim().isEmpty()) {
            throw new IllegalArgumentException("crypto.aes.key 不可為空");
        }
        byte[] decodedKey;
        try {
            decodedKey = Base64.getDecoder().decode(keyBase64.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("無效的 Base64 編碼金鑰: " + e.getMessage(), e);
        }
        int actualBits = decodedKey.length * 8;
        if (actualBits != keySize) {
            throw new IllegalArgumentException(
                    String.format("金鑰長度錯誤，預期: %d bits，實際: %d bits", keySize, actualBits));
        }
        return new SecretKeySpec(decodedKey, "AES");
    }

    public String getTransformation() {
        return transformation;
    }

    public int getIvLength() {
        return ivLength;
    }

    public int getGcmTagLength() {
        return gcmTagLength;
    }
}

