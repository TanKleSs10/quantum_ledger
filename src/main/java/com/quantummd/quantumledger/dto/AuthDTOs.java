package com.quantummd.quantumledger.dto;

import com.quantummd.quantumledger.entity.AuthorizationStatus;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.entity.User;
import com.quantummd.quantumledger.entity.UserChannelIdentity;

public final class AuthDTOs {
    private AuthDTOs() {
    }

    public record LoginResult(
            User user,
            boolean isNewUser,
            AuthorizationStatus authorizationStatus
    ) {
    }

    public record AuthorizedFinancialContext(
            UserChannelIdentity identity,
            FinancialProfile profile
    ) {
    }
}
