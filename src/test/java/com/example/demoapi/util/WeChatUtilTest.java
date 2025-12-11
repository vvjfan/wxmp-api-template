package com.example.demoapi.util;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class WeChatUtilTest {

    @Test
    void testDecrypt() {
        try {
            // 准备测试数据
            String content = "{\"phoneNumber\":\"13800138000\",\"purePhoneNumber\":\"13800138000\",\"countryCode\":\"86\"}";
            
            // 模拟微信加密过程
            String sessionKey = "tiihtNczf5v6AKRyjwEUhQ==";
            String iv = "r7BXXKkLb8qrSNn05n0qiA==";
            
            // 加密数据
            byte[] keyBytes = Base64.getDecoder().decode(sessionKey);
            byte[] ivBytes = Base64.getDecoder().decode(iv);
            byte[] contentBytes = content.getBytes(StandardCharsets.UTF_8);
            
            Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
            SecretKeySpec spec = new SecretKeySpec(keyBytes, "AES");
            IvParameterSpec ivParameterSpec = new IvParameterSpec(ivBytes);
            cipher.init(Cipher.ENCRYPT_MODE, spec, ivParameterSpec);
            
            byte[] encryptedBytes = cipher.doFinal(contentBytes);
            String encryptedData = Base64.getEncoder().encodeToString(encryptedBytes);
            
            // 测试解密
            String decrypted = WeChatUtil.decrypt(encryptedData, sessionKey, iv);
            
            assertEquals(content, decrypted);
        } catch (Exception e) {
            fail("解密过程中发生异常: " + e.getMessage());
        }
    }

    @Test
    void testDecryptWithInvalidData() {
        assertThrows(RuntimeException.class, () -> {
            WeChatUtil.decrypt("invalid_data", "invalid_key", "invalid_iv");
        });
    }
}