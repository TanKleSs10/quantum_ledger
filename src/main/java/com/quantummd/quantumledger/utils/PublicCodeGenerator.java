package com.quantummd.quantumledger.utils;

import java.security.SecureRandom;

public final class PublicCodeGenerator {
    private static final int CODE_LENGTH = 5;
    private static final char[] ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789".toCharArray();
    private static final SecureRandom RANDOM = new SecureRandom();

    private PublicCodeGenerator() {
    }

    public static String generate() {
        StringBuilder code = new StringBuilder(CODE_LENGTH);

        for (int index = 0; index < CODE_LENGTH; index++) {
            code.append(ALPHABET[RANDOM.nextInt(ALPHABET.length)]);
        }

        return code.toString();
    }
}
