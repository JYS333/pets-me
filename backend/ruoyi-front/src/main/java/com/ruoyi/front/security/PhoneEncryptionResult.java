package com.ruoyi.front.security;

/**
 * 手机号加密结果。
 *
 * @param ciphertext 可逆密文
 * @param hash 用于索引和等值查询的 HMAC
 */
public record PhoneEncryptionResult(String ciphertext, String hash)
{
    @Override
    public String toString()
    {
        return "PhoneEncryptionResult[ciphertext=***, hash=***]";
    }
}
