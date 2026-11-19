package com.ruoyi.pets.security;

import com.ruoyi.pets.config.PhoneCryptoProperties;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Service;

/**
 * 手机号 AES-GCM 加密与 HMAC 索引。
 */
@Service
public class PhoneCryptoService
{
    private static final String CIPHER_TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_IV_LENGTH = 12;
    private static final int GCM_TAG_LENGTH = 128;
    private static final String VERSION_PREFIX = "v1:";

    private final SecretKeySpec aesKey;
    private final SecretKeySpec hmacKey;
    private final SecureRandom secureRandom = new SecureRandom();

    public PhoneCryptoService(PhoneCryptoProperties properties)
    {
        this.aesKey = new SecretKeySpec(
                decodeKey(properties.getAesKey(), "pets.phone.crypto.aes-key"), "AES");
        this.hmacKey = new SecretKeySpec(
                decodeKey(properties.getHmacKey(), "pets.phone.crypto.hmac-key"), "HmacSHA256");
        if (aesKey.getEncoded().length != 32)
        {
            throw new IllegalArgumentException("pets.phone.crypto.aes-key 必须是 256 bit");
        }
        if (hmacKey.getEncoded().length < 32)
        {
            throw new IllegalArgumentException("pets.phone.crypto.hmac-key 至少需要 256 bit");
        }
    }

    public PhoneEncryptionResult encrypt(String countryCode, String phone)
    {
        try
        {
            byte[] iv = new byte[GCM_IV_LENGTH];
            secureRandom.nextBytes(iv);
            Cipher cipher = Cipher.getInstance(CIPHER_TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, aesKey, new GCMParameterSpec(GCM_TAG_LENGTH, iv));
            byte[] encrypted = cipher.doFinal(phone.getBytes(StandardCharsets.UTF_8));
            byte[] payload = new byte[iv.length + encrypted.length];
            System.arraycopy(iv, 0, payload, 0, iv.length);
            System.arraycopy(encrypted, 0, payload, iv.length, encrypted.length);
            return new PhoneEncryptionResult(
                    VERSION_PREFIX + Base64.getEncoder().encodeToString(payload),
                    hmac(countryCode, phone));
        }
        catch (GeneralSecurityException e)
        {
            throw new IllegalStateException("手机号加密失败", e);
        }
    }

    /**
     * 生成手机号 HMAC 索引，用于唯一性校验与审计比对。
     *
     * <p>索引不可逆且不依赖 AES 密钥，可以落库和进审计日志；明文手机号禁止落库或入日志。</p>
     *
     * @param countryCode 国家码
     * @param phone 规范化手机号
     * @return 十六进制 HMAC-SHA256
     */
    public String hash(String countryCode, String phone)
    {
        return hmac(countryCode, phone);
    }

    public String decrypt(String ciphertext)
    {
        if (ciphertext == null || !ciphertext.startsWith(VERSION_PREFIX))
        {
            throw new IllegalArgumentException("手机号密文格式错误");
        }
        try
        {
            byte[] payload = Base64.getDecoder().decode(ciphertext.substring(VERSION_PREFIX.length()));
            if (payload.length <= GCM_IV_LENGTH)
            {
                throw new IllegalArgumentException("手机号密文格式错误");
            }
            byte[] iv = new byte[GCM_IV_LENGTH];
            byte[] encrypted = new byte[payload.length - GCM_IV_LENGTH];
            System.arraycopy(payload, 0, iv, 0, iv.length);
            System.arraycopy(payload, iv.length, encrypted, 0, encrypted.length);
            Cipher cipher = Cipher.getInstance(CIPHER_TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, aesKey, new GCMParameterSpec(GCM_TAG_LENGTH, iv));
            return new String(cipher.doFinal(encrypted), StandardCharsets.UTF_8);
        }
        catch (GeneralSecurityException e)
        {
            throw new IllegalStateException("手机号解密失败", e);
        }
    }

    public String mask(String countryCode, String phone)
    {
        if (phone == null || phone.length() < 7)
        {
            return "****";
        }
        if ("86".equals(countryCode) && phone.length() == 11)
        {
            return phone.substring(0, 3) + "****" + phone.substring(7);
        }
        return phone.substring(0, Math.min(3, phone.length() - 4))
                + "****" + phone.substring(phone.length() - 4);
    }

    private String hmac(String countryCode, String phone)
    {
        try
        {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(hmacKey);
            byte[] digest = mac.doFinal((countryCode + ":" + phone).getBytes(StandardCharsets.UTF_8));
            return toHex(digest);
        }
        catch (GeneralSecurityException e)
        {
            throw new IllegalStateException("手机号索引生成失败", e);
        }
    }

    private byte[] decodeKey(String value, String propertyName)
    {
        if (value == null || value.isBlank())
        {
            throw new IllegalArgumentException(propertyName + " 未配置");
        }
        try
        {
            return Base64.getDecoder().decode(value);
        }
        catch (IllegalArgumentException e)
        {
            throw new IllegalArgumentException(propertyName + " 必须是 Base64 编码", e);
        }
    }

    private String toHex(byte[] value)
    {
        return HexFormat.of().formatHex(value);
    }
}
