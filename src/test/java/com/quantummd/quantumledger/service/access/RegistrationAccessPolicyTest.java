package com.quantummd.quantumledger.service.access;

import com.quantummd.quantumledger.entity.Channel;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RegistrationAccessPolicyTest {

    @Test
    void allowlistAuthorizesOnlyConfiguredTelegramIds() {
        RegistrationAccessPolicy policy = new RegistrationAccessPolicy(
                RegistrationMode.ALLOWLIST,
                "123, 456"
        );

        assertThat(policy.canAuthorize(Channel.TELEGRAM, "123")).isTrue();
        assertThat(policy.canAuthorize(Channel.TELEGRAM, "789")).isFalse();
        assertThat(policy.canAuthorize(Channel.WHATSAPP, "123")).isFalse();
    }

    @Test
    void openModeAuthorizesAnyIdentity() {
        RegistrationAccessPolicy policy = new RegistrationAccessPolicy(RegistrationMode.OPEN, "");

        assertThat(policy.canAuthorize(Channel.TELEGRAM, "123")).isTrue();
        assertThat(policy.canAuthorize(Channel.WEB, "user@example.com")).isTrue();
    }

    @Test
    void closedModeRejectsAnyIdentity() {
        RegistrationAccessPolicy policy = new RegistrationAccessPolicy(RegistrationMode.CLOSED, "123");

        assertThat(policy.canAuthorize(Channel.TELEGRAM, "123")).isFalse();
    }
}
