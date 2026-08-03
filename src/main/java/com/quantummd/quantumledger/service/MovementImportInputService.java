package com.quantummd.quantumledger.service;

import com.quantummd.quantumledger.dto.ChatDTOs.IncomingMessageDTO;
import com.quantummd.quantumledger.dto.ImportDTOs.ImportLineIssue;
import com.quantummd.quantumledger.dto.ImportDTOs.ImportPreviewResult;
import com.quantummd.quantumledger.usecase.MovementImportUseCase;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

@Service
public class MovementImportInputService {
    private static final int MAX_VISIBLE_ISSUES = 10;

    private final MovementInputParser parser;
    private final MovementImportUseCase importUseCase;

    public MovementImportInputService(
            MovementInputParser parser,
            MovementImportUseCase importUseCase
    ) {
        this.parser = parser;
        this.importUseCase = importUseCase;
    }

    public boolean looksLikeBatch(String rawText) {
        if (rawText == null || !rawText.matches("(?s).*\\R.*")) {
            return false;
        }
        List<String> lines = nonEmptyLines(rawText);
        return lines.size() > 1 && lines.stream()
                .anyMatch(line -> parser.looksLikeMovement(line) || parser.looksLikeTransfer(line));
    }

    public String handle(IncomingMessageDTO incoming) {
        try {
            ImportPreviewResult result = importUseCase.createPreview(
                    incoming.channel(), incoming.externalUserId(), incoming.rawText()
            );
            return formatPreview(result);
        } catch (IllegalArgumentException exception) {
            return exception.getMessage();
        }
    }

    private String formatPreview(ImportPreviewResult result) {
        StringBuilder response = new StringBuilder(result.repeated()
                ? "Este bloque coincide con una importación reciente."
                : "Vista previa de importación creada.");
        response.append("\nCódigo: ").append(result.publicCode())
                .append("\nLíneas válidas: ").append(result.validLines())
                .append("\nLíneas con error: ").append(result.invalidLines());

        result.issues().stream().limit(MAX_VISIBLE_ISSUES)
                .forEach(issue -> appendIssue(response, issue));
        if (result.issues().size() > MAX_VISIBLE_ISSUES) {
            response.append("\n- Hay ")
                    .append(result.issues().size() - MAX_VISIBLE_ISSUES)
                    .append(" errores adicionales.");
        }

        if (result.validLines() > 0) {
            response.append("\n\nPara crear los movimientos:")
                    .append("\n/importar ").append(result.publicCode()).append(", confirmar");
        } else {
            response.append("\n\nCorrige el bloque y envíalo nuevamente.");
        }
        return response.toString();
    }

    private void appendIssue(StringBuilder response, ImportLineIssue issue) {
        response.append("\n- Línea ").append(issue.lineNumber()).append(": ").append(issue.message());
    }

    private List<String> nonEmptyLines(String rawText) {
        return Arrays.stream(rawText.split("\\R", -1))
                .map(String::trim)
                .filter(line -> !line.isBlank())
                .toList();
    }
}
