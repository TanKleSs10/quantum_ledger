package com.quantummd.quantumledger.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class MovementDraftParserTest {
    private final MovementDraftParser parser = new MovementDraftParser();

    @Test
    void parsesAmountAndDescriptionAsDraftMissingAccount() {
        var candidate = parser.parse("108, boletos de cine").orElseThrow();
        assertThat(candidate.amount()).isEqualByComparingTo(new BigDecimal("108"));
        assertThat(candidate.description()).isEqualTo("boletos de cine");
        assertThat(candidate.accountAlias()).isNull();
    }

    @Test
    void preservesOptionalDate() {
        var candidate = parser.parse("2026-07-18, 108, boletos de cine").orElseThrow();
        assertThat(candidate.date()).isEqualTo(LocalDate.of(2026, 7, 18));
        assertThat(candidate.accountAlias()).isNull();
    }

    @Test
    void acceptsAmountOnlyAsIncompleteMovement() {
        var candidate = parser.parse("108").orElseThrow();
        assertThat(candidate.amount()).isEqualByComparingTo(new BigDecimal("108"));
        assertThat(candidate.accountAlias()).isNull();
        assertThat(candidate.description()).isNull();
    }

    @Test
    void ignoresOrdinaryConversation() {
        assertThat(parser.parse("Hola, ¿cómo estoy este mes?")).isEmpty();
        assertThat(parser.parse("Hola")).isEmpty();
    }
}
