package com.quantummd.quantumledger.service.access;

import com.quantummd.quantumledger.entity.Channel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class RegistrationAccessPolicy {
    private final RegistrationMode mode;
    private final Set<String> telegramAllowedIds;

    public RegistrationAccessPolicy(
            @Value("${quantum.access.registration-mode:ALLOWLIST}") RegistrationMode mode,
            @Value("${quantum.access.telegram-allowed-ids:}") String telegramAllowedIds
    ) {
        this.mode = mode;
        this.telegramAllowedIds = parseAllowedIds(telegramAllowedIds);
    }

    public boolean canAuthorize(Channel channel, String externalId) {
        return switch (mode) {
            case OPEN -> true;
            case CLOSED -> false;
            case ALLOWLIST -> channel == Channel.TELEGRAM
                    && externalId != null
                    && telegramAllowedIds.contains(externalId.trim());
        };
    }

    private Set<String> parseAllowedIds(String configuredIds) {
        if (configuredIds == null || configuredIds.isBlank()) {
            return Set.of();
        }

        return Arrays.stream(configuredIds.split(","))
                .map(String::trim)
                .filter(id -> !id.isBlank())
                .collect(Collectors.toUnmodifiableSet());
    }
}
