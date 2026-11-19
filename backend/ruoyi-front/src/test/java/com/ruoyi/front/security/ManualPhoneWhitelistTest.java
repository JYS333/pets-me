package com.ruoyi.front.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.ruoyi.front.config.FrontManualPhoneAuthProperties;
import com.ruoyi.front.config.FrontUserRegistrationProperties;
import com.ruoyi.pets.service.auth.PhoneWhitelistService;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ManualPhoneWhitelistTest
{
    private static final String ENV_PHONE = "13800001111";
    private static final String DB_PHONE = "13700003333";

    @Test
    void parseSupportsCommaSemicolonAndWhitespaceSeparators()
    {
        Set<String> parsed = ManualPhoneWhitelist.parse(
                " 13800001111,13900002222;  13700003333\n13600004444，13500005555；13400006666 ");

        assertThat(parsed).containsExactly(
                "13800001111", "13900002222", "13700003333", "13600004444", "13500005555", "13400006666");
    }

    @Test
    void parseIgnoresBlankAndInvalidEntries()
    {
        Set<String> parsed = ManualPhoneWhitelist.parse("13800001111,,12345,12800001111,13900002222abc, ,");

        assertThat(parsed).containsExactly("13800001111");
    }

    @Test
    void emptyEnvWhitelistFallsBackToDatabaseWhitelist()
    {
        PhoneWhitelistService service = mock(PhoneWhitelistService.class);
        when(service.isAllowed(anyString())).thenAnswer(invocation -> DB_PHONE.equals(invocation.getArgument(0)));
        ManualPhoneWhitelist whitelist = whitelist(true, "", service);

        assertThat(whitelist.envSize()).isZero();
        assertThat(whitelist.isAllowed(ENV_PHONE)).isFalse();
        assertThat(whitelist.isAllowed(DB_PHONE)).isTrue();
    }

    @Test
    void envWhitelistIsMergedWithDatabaseWhitelist()
    {
        PhoneWhitelistService service = mock(PhoneWhitelistService.class);
        when(service.isAllowed(anyString())).thenAnswer(invocation -> DB_PHONE.equals(invocation.getArgument(0)));
        ManualPhoneWhitelist whitelist = whitelist(true, ENV_PHONE, service);

        assertThat(whitelist.isAllowed(ENV_PHONE)).isTrue();
        assertThat(whitelist.isAllowed(DB_PHONE)).isTrue();
        assertThat(whitelist.isAllowed("13900009999")).isFalse();
        assertThat(whitelist.isAllowed(null)).isFalse();
    }

    @Test
    void disabledEntryDeniesEvenWhitelistedPhone()
    {
        PhoneWhitelistService service = mock(PhoneWhitelistService.class);
        when(service.isAllowed(anyString())).thenReturn(true);
        ManualPhoneWhitelist whitelist = whitelist(false, ENV_PHONE, service);

        assertThat(whitelist.isEnabled()).isFalse();
        assertThat(whitelist.isAllowed(ENV_PHONE)).isFalse();
        assertThat(whitelist.isAllowed(DB_PHONE)).isFalse();
    }

    private ManualPhoneWhitelist whitelist(boolean enabled, String raw, PhoneWhitelistService service)
    {
        FrontManualPhoneAuthProperties properties = new FrontManualPhoneAuthProperties();
        properties.setEnabled(enabled);
        properties.setWhitelist(raw);
        FrontUserRegistrationProperties registration = new FrontUserRegistrationProperties();
        registration.setEnabled(enabled);
        return new ManualPhoneWhitelist(properties, registration, service);
    }
}
