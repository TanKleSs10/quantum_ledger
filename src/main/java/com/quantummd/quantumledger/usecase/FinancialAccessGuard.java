package com.quantummd.quantumledger.usecase;

import com.quantummd.quantumledger.dto.AuthDTOs.AuthorizedFinancialContext;
import com.quantummd.quantumledger.entity.AuthorizationStatus;
import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.entity.UserChannelIdentity;
import com.quantummd.quantumledger.service.LoginService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class FinancialAccessGuard {
    private static final Logger log = LoggerFactory.getLogger(FinancialAccessGuard.class);

    private final LoginService loginService;

    public FinancialAccessGuard(LoginService loginService) {
        this.loginService = loginService;
    }

    @Transactional(readOnly = true)
    public AuthorizedFinancialContext requireAuthorizedProfile(Channel channel, String externalId) {
        UserChannelIdentity identity = loginService.findIdentity(channel, externalId)
                .orElseThrow(() -> {
                    log.warn("event=financial_access outcome=rejected channel={} reason=identity_not_found", channel);
                    return new IllegalArgumentException("Primero debes iniciar con /start.");
                });

        requireAuthorized(identity);

        FinancialProfile activeProfile = identity.getActiveProfile();
        if (activeProfile == null || activeProfile.getId() == null) {
            log.warn("event=financial_access outcome=rejected channel={} reason=active_profile_missing", channel);
            throw new IllegalArgumentException(
                    "No tienes un perfil financiero activo. Usa /start para continuar."
            );
        }

        FinancialProfile ownedProfile = loginService.findOwnedActiveProfile(
                activeProfile.getId(),
                identity.getUser()
        ).orElseThrow(() -> {
            log.warn("event=financial_access outcome=rejected channel={} reason=profile_ownership", channel);
            return new IllegalArgumentException(
                    "El perfil financiero activo no está disponible para este usuario."
            );
        });

        log.debug("event=financial_access outcome=authorized channel={} profileId={}",
                channel, ownedProfile.getId());
        return new AuthorizedFinancialContext(identity, ownedProfile);
    }

    private void requireAuthorized(UserChannelIdentity identity) {
        AuthorizationStatus status = identity.getAuthorizationStatus();

        if (status == AuthorizationStatus.AUTHORIZED) {
            return;
        }

        if (status == AuthorizationStatus.REVOKED) {
            log.warn("event=financial_access outcome=rejected channel={} reason=revoked",
                    identity.getChannel());
            throw new IllegalArgumentException(
                    "El acceso de este chat fue revocado."
            );
        }

        log.warn("event=financial_access outcome=rejected channel={} reason=not_authorized status={}",
                identity.getChannel(), status);
        throw new IllegalArgumentException(
                "Este chat todavía no está autorizado."
        );
    }
}
