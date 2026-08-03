package com.quantummd.quantumledger.service;

import com.quantummd.quantumledger.dto.MovementDTOs.ValidatedMovementInput;
import com.quantummd.quantumledger.dto.MovementDTOs.ValidatedTransferInput;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class MovementInputParserTest {
    private final MovementInputParser parser = new MovementInputParser();

    @Test
    void parsesExpenseWithoutDate() {
        ValidatedMovementInput result = parser.parseMovement("108, Nu, boletos de cine");

        assertThat(result.date()).isEqualTo(LocalDate.now());
        assertThat(result.amount()).isEqualByComparingTo(new BigDecimal("108"));
        assertThat(result.account()).isEqualTo("Nu");
        assertThat(result.description()).isEqualTo("boletos de cine");
    }

    @Test
    void parsesTransferWithDate() {
        ValidatedTransferInput result = parser.parseTransfer(
                "2026-07-18, 500, BBVA -> Efectivo, retiro"
        );

        assertThat(result.date()).isEqualTo(LocalDate.of(2026, 7, 18));
        assertThat(result.amount()).isEqualByComparingTo(new BigDecimal("500"));
        assertThat(result.sourceAccount()).isEqualTo("BBVA");
        assertThat(result.destinationAccount()).isEqualTo("Efectivo");
    }

    @Test
    void detectsMovementAndTransferFormats() {
        assertThat(parser.looksLikeMovement("108, Nu, boletos de cine")).isTrue();
        assertThat(parser.looksLikeTransfer("500, BBVA -> Efectivo, retiro")).isTrue();
        assertThat(parser.looksLikeMovement("Hola")).isFalse();
    }
}
