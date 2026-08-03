package com.quantummd.quantumledger.usecase;

import com.quantummd.quantumledger.dto.AuthDTOs.AuthorizedFinancialContext;
import com.quantummd.quantumledger.dto.CategoryDTOs.CategoryResolution;
import com.quantummd.quantumledger.dto.ImportDTOs.CreateImportBatchRequest;
import com.quantummd.quantumledger.dto.ImportDTOs.ImportConfirmationResult;
import com.quantummd.quantumledger.dto.ImportDTOs.ImportLineData;
import com.quantummd.quantumledger.dto.ImportDTOs.ImportLineIssue;
import com.quantummd.quantumledger.dto.ImportDTOs.ImportPreviewResult;
import com.quantummd.quantumledger.dto.MovementDTOs.CreateMovementRequest;
import com.quantummd.quantumledger.dto.MovementDTOs.CreatePendingCategorizationRequest;
import com.quantummd.quantumledger.dto.MovementDTOs.ValidatedMovementInput;
import com.quantummd.quantumledger.dto.MovementDTOs.ValidatedTransferInput;
import com.quantummd.quantumledger.entity.Account;
import com.quantummd.quantumledger.entity.Category;
import com.quantummd.quantumledger.entity.CategorizationStatus;
import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.entity.Movement;
import com.quantummd.quantumledger.entity.MovementImportBatch;
import com.quantummd.quantumledger.entity.MovementImportBatchStatus;
import com.quantummd.quantumledger.entity.MovementImportLine;
import com.quantummd.quantumledger.entity.MovementImportLineStatus;
import com.quantummd.quantumledger.entity.MovementPurpose;
import com.quantummd.quantumledger.entity.MovementType;
import com.quantummd.quantumledger.service.AccountService;
import com.quantummd.quantumledger.service.MovementImportService;
import com.quantummd.quantumledger.service.MovementInputParser;
import com.quantummd.quantumledger.service.MovementService;
import com.quantummd.quantumledger.service.PendingCategorizationService;
import com.quantummd.quantumledger.utils.PublicCodeGenerator;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Component
public class MovementImportUseCase {
    private static final int MAX_LINES = 100;
    private static final int MAX_LINE_LENGTH = 500;
    private static final int PUBLIC_CODE_ATTEMPTS = 5;
    private static final int RECENT_DUPLICATE_MINUTES = 10;
    private static final int PREVIEW_EXPIRATION_HOURS = 24;

    private final FinancialAccessGuard accessGuard;
    private final MovementInputParser parser;
    private final AccountService accountService;
    private final MovementImportService importService;
    private final MovementService movementService;
    private final PendingCategorizationService pendingService;
    private final ResolveCategoryUseCase resolveCategoryUseCase;

    public MovementImportUseCase(
            FinancialAccessGuard accessGuard,
            MovementInputParser parser,
            AccountService accountService,
            MovementImportService importService,
            MovementService movementService,
            PendingCategorizationService pendingService,
            ResolveCategoryUseCase resolveCategoryUseCase
    ) {
        this.accessGuard = accessGuard;
        this.parser = parser;
        this.accountService = accountService;
        this.importService = importService;
        this.movementService = movementService;
        this.pendingService = pendingService;
        this.resolveCategoryUseCase = resolveCategoryUseCase;
    }

    @Transactional
    public ImportPreviewResult createPreview(Channel channel, String externalId, String rawText) {
        AuthorizedFinancialContext context = accessGuard.requireAuthorizedProfile(channel, externalId);
        List<NumberedLine> lines = numberedLines(rawText);
        if (lines.size() < 2) {
            throw new IllegalArgumentException("La importación requiere al menos dos líneas no vacías.");
        }
        if (lines.size() > MAX_LINES) {
            throw new IllegalArgumentException("Puedes importar hasta " + MAX_LINES + " movimientos por bloque.");
        }

        String contentHash = contentHash(lines);
        Optional<MovementImportBatch> recent = importService.findRecentByHash(
                context.profile(),
                contentHash,
                LocalDateTime.now().minusMinutes(RECENT_DUPLICATE_MINUTES)
        );
        if (recent.isPresent()) {
            return previewResult(recent.get(), true);
        }

        List<ImportLineData> parsedLines = lines.stream()
                .map(line -> parseLine(context.profile(), line))
                .toList();
        MovementImportBatch batch = importService.create(new CreateImportBatchRequest(
                context.profile(),
                context.identity(),
                generateBatchCode(context.profile()),
                contentHash,
                LocalDateTime.now().plusHours(PREVIEW_EXPIRATION_HOURS),
                parsedLines
        ));
        return previewResult(batch, false);
    }

    @Transactional
    public ImportConfirmationResult confirm(Channel channel, String externalId, String publicCode) {
        AuthorizedFinancialContext context = accessGuard.requireAuthorizedProfile(channel, externalId);
        MovementImportBatch batch = importService.findForUpdate(context.profile(), normalizeCode(publicCode));
        List<MovementImportLine> lines = importService.listLines(batch);

        if (batch.getStatus() == MovementImportBatchStatus.COMPLETED) {
            return confirmationResult(batch, lines, true);
        }
        if (batch.getStatus() != MovementImportBatchStatus.PREVIEW) {
            throw new IllegalArgumentException("La importación ya no está disponible para confirmar.");
        }
        if (batch.getExpiresAt().isBefore(LocalDateTime.now())) {
            importService.markExpired(batch);
            throw new IllegalArgumentException("La vista previa expiró. Envía nuevamente el bloque para importarlo.");
        }
        if (batch.getValidLines() == 0) {
            throw new IllegalArgumentException("La importación no contiene líneas válidas.");
        }

        for (MovementImportLine line : lines) {
            if (line.getStatus() != MovementImportLineStatus.VALID) {
                continue;
            }
            Movement movement = createMovement(context, line);
            importService.markImported(line, movement);
        }
        importService.markCompleted(batch);
        return confirmationResult(batch, lines, false);
    }

    private ImportLineData parseLine(FinancialProfile profile, NumberedLine line) {
        String persistedRaw = line.text().length() > MAX_LINE_LENGTH
                ? line.text().substring(0, MAX_LINE_LENGTH)
                : line.text();
        if (line.text().length() > MAX_LINE_LENGTH) {
            return invalidLine(line.number(), persistedRaw, "LINE_TOO_LONG");
        }

        try {
            if (parser.looksLikeTransfer(line.text())) {
                ValidatedTransferInput input = parser.parseTransfer(line.text());
                Account source = requireAccount(profile, input.sourceAccount());
                Account destination = requireAccount(profile, input.destinationAccount());
                if (source.getId().equals(destination.getId())) {
                    return invalidLine(line.number(), persistedRaw, "SAME_ACCOUNT");
                }
                return new ImportLineData(line.number(), MovementImportLineStatus.VALID,
                        MovementType.TRANSFER, source, destination, input.amount(), input.date(),
                        input.description(), persistedRaw, null);
            }
            if (parser.looksLikeMovement(line.text())) {
                ValidatedMovementInput input = parser.parseMovement(line.text());
                Account source = requireAccount(profile, input.account());
                return new ImportLineData(line.number(), MovementImportLineStatus.VALID,
                        MovementType.EXPENSE, source, null, input.amount(), input.date(),
                        input.description(), persistedRaw, null);
            }
            return invalidLine(line.number(), persistedRaw, "INVALID_FORMAT");
        } catch (RuntimeException exception) {
            return invalidLine(line.number(), persistedRaw, "INVALID_DATA");
        }
    }

    private Movement createMovement(AuthorizedFinancialContext context, MovementImportLine line) {
        if (line.getMovementType() == MovementType.TRANSFER) {
            return persistMovement(context, line, null, CategorizationStatus.NOT_APPLICABLE);
        }

        Optional<CategoryResolution> category = resolveCategoryUseCase.resolveByKeyword(
                context.profile(),
                line.getDescription()
        );
        Movement movement = persistMovement(
                context,
                line,
                category.map(CategoryResolution::category).orElse(null),
                category.isPresent() ? CategorizationStatus.CONFIRMED : CategorizationStatus.PENDING
        );
        if (category.isEmpty()) {
            pendingService.create(new CreatePendingCategorizationRequest(
                    context.identity(), movement, null, movement.getDescription(), null, BigDecimal.ZERO
            ));
        }
        return movement;
    }

    private Movement persistMovement(
            AuthorizedFinancialContext context,
            MovementImportLine line,
            Category category,
            CategorizationStatus categorizationStatus
    ) {
        return movementService.create(new CreateMovementRequest(
                context.profile(), context.identity(), generateMovementCode(context.profile()),
                line.getSourceAccount(), line.getDestinationAccount(), category, categorizationStatus,
                line.getMovementType(), line.getAmount(), line.getDescription(), line.getRawInput(),
                line.getMovementDate(), MovementPurpose.PERSONAL, false, context.identity().getChannel()
        ));
    }

    private ImportPreviewResult previewResult(MovementImportBatch batch, boolean repeated) {
        List<MovementImportLine> lines = importService.listLines(batch);
        List<ImportLineIssue> issues = lines.stream()
                .filter(line -> line.getStatus() == MovementImportLineStatus.INVALID)
                .map(line -> new ImportLineIssue(line.getLineNumber(), errorMessage(line.getErrorCode())))
                .toList();
        return new ImportPreviewResult(batch.getPublicCode(), batch.getTotalLines(),
                batch.getValidLines(), batch.getInvalidLines(), issues, repeated);
    }

    private ImportConfirmationResult confirmationResult(
            MovementImportBatch batch,
            List<MovementImportLine> lines,
            boolean alreadyConfirmed
    ) {
        int imported = (int) lines.stream().filter(line -> line.getStatus() == MovementImportLineStatus.IMPORTED).count();
        int pending = (int) lines.stream()
                .filter(line -> line.getMovement() != null)
                .filter(line -> line.getMovement().getCategorizationStatus() == CategorizationStatus.PENDING)
                .count();
        return new ImportConfirmationResult(batch.getPublicCode(), imported, pending,
                batch.getInvalidLines(), alreadyConfirmed);
    }

    private ImportLineData invalidLine(int lineNumber, String rawInput, String errorCode) {
        return new ImportLineData(lineNumber, MovementImportLineStatus.INVALID, null,
                null, null, null, null, null, rawInput, errorCode);
    }

    private Account requireAccount(FinancialProfile profile, String alias) {
        return accountService.findByAlias(profile, alias)
                .orElseThrow(() -> new IllegalArgumentException("ACCOUNT_NOT_FOUND"));
    }

    private List<NumberedLine> numberedLines(String rawText) {
        String[] rawLines = rawText == null ? new String[0] : rawText.split("\\R", -1);
        List<NumberedLine> lines = new ArrayList<>();
        for (int index = 0; index < rawLines.length; index++) {
            String text = rawLines[index].trim();
            if (!text.isBlank()) {
                lines.add(new NumberedLine(index + 1, text));
            }
        }
        return lines;
    }

    private String contentHash(List<NumberedLine> lines) {
        String normalized = lines.stream().map(NumberedLine::text)
                .map(String::trim).map(value -> value.toLowerCase(Locale.ROOT))
                .reduce((a, b) -> a + "\n" + b).orElse("");
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(normalized.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 no está disponible.", exception);
        }
    }

    private String generateBatchCode(FinancialProfile profile) {
        for (int attempt = 0; attempt < PUBLIC_CODE_ATTEMPTS; attempt++) {
            String code = PublicCodeGenerator.generate();
            if (!importService.existsByPublicCode(profile, code)) {
                return code;
            }
        }
        throw new IllegalStateException("No fue posible generar el código de importación.");
    }

    private String generateMovementCode(FinancialProfile profile) {
        for (int attempt = 0; attempt < PUBLIC_CODE_ATTEMPTS; attempt++) {
            String code = PublicCodeGenerator.generate();
            if (!movementService.existsByPublicCode(profile, code)) {
                return code;
            }
        }
        throw new IllegalStateException("No fue posible generar un código de movimiento.");
    }

    private String normalizeCode(String publicCode) {
        String normalized = publicCode == null ? "" : publicCode.trim().toUpperCase(Locale.ROOT);
        if (!normalized.matches("[A-Z0-9]{5}")) {
            throw new IllegalArgumentException("El código de importación debe contener 5 caracteres.");
        }
        return normalized;
    }

    private String errorMessage(String errorCode) {
        return switch (errorCode == null ? "" : errorCode) {
            case "LINE_TOO_LONG" -> "supera 500 caracteres";
            case "SAME_ACCOUNT" -> "la cuenta origen y destino son iguales";
            case "INVALID_DATA" -> "contiene una cuenta o dato inválido";
            default -> "no tiene un formato de movimiento válido";
        };
    }

    private record NumberedLine(int number, String text) {
    }
}
