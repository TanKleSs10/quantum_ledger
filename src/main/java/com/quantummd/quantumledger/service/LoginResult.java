package com.quantummd.quantumledger.service;

import com.quantummd.quantumledger.entity.User;

public record LoginResult(User user, boolean isNewUser) {
}
