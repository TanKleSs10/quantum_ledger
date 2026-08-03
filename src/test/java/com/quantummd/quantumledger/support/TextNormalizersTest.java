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
        assertThat(TextNormalizers.matchingKeyword("  Nómina  ")).isEqualTo("nomina");
    }

    @Test
    void trimmedOriginalKeepsTextCase() {
        assertThat(TextNormalizers.trimmedOriginal("  Pago Uber  ")).isEqualTo("Pago Uber");
    }

    @Test
    void unicodeSpacesBecomeRegularSpacesWithoutRemovingLineBreaks() {
        assertThat(TextNormalizers.normalizeUnicodeSpaces("/cuenta\u00A0nueva\nNu"))
                .isEqualTo("/cuenta nueva\nNu");
    }

    @Test
    void blankValuesBecomeNull() {
        assertThat(TextNormalizers.enumKey("   ")).isNull();
        assertThat(TextNormalizers.matchingKeyword("   ")).isNull();
        assertThat(TextNormalizers.trimmedOriginal("   ")).isNull();
    }
}
