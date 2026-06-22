package com.quantummd.quantumledger.support;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TextNormalizersTest {

    @Test
    void enumKeyTrimsAndStoresUppercase() {
        assertThat(TextNormalizers.enumKey(" whatsapp ")).isEqualTo("WHATSAPP");
    }

    @Test
    void matchingKeywordTrimsAndStoresLowercase() {
        assertThat(TextNormalizers.matchingKeyword("  Comida  ")).isEqualTo("comida");
    }

    @Test
    void trimmedOriginalKeepsTextCase() {
        assertThat(TextNormalizers.trimmedOriginal("  Pago Uber  ")).isEqualTo("Pago Uber");
    }

    @Test
    void blankValuesBecomeNull() {
        assertThat(TextNormalizers.enumKey("   ")).isNull();
        assertThat(TextNormalizers.matchingKeyword("   ")).isNull();
        assertThat(TextNormalizers.trimmedOriginal("   ")).isNull();
    }
}
