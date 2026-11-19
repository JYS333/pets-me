package com.ruoyi.pets.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import com.ruoyi.pets.config.PhoneCryptoProperties;
import java.util.Base64;
import org.junit.jupiter.api.Test;

class PhoneCryptoServiceTest
{
    @Test
    void shouldEncryptDecryptHashAndMaskPhone()
    {
        byte[] key = new byte[32];
        for (int i = 0; i < key.length; i++)
        {
            key[i] = (byte) i;
        }
        String encoded = Base64.getEncoder().encodeToString(key);
        PhoneCryptoProperties properties = new PhoneCryptoProperties();
        properties.setAesKey(encoded);
        properties.setHmacKey(encoded);
        PhoneCryptoService service = new PhoneCryptoService(properties);

        PhoneEncryptionResult first = service.encrypt("86", "13812345678");
        PhoneEncryptionResult second = service.encrypt("86", "13812345678");

        assertNotEquals(first.ciphertext(), second.ciphertext());
        assertEquals("13812345678", service.decrypt(first.ciphertext()));
        assertEquals(first.hash(), second.hash());
        assertEquals("138****5678", service.mask("86", "13812345678"));
    }
}
