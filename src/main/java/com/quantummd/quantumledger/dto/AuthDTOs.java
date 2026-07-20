package com.quantummd.quantumledger.dto;

import com.quantummd.quantumledger.entity.User;

public final class AuthDTOs {
    private AuthDTOs() {
    }

    public record LoginResult(User user, boolean isNewUser) {
    }
}
