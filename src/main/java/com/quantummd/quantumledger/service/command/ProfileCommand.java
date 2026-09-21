package com.quantummd.quantumledger.service.command;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.quantummd.quantumledger.dto.ChatDTOs.IncomingMessageDTO;
import com.quantummd.quantumledger.dto.ProfileDTOs.ProfileResponse;
import com.quantummd.quantumledger.dto.ProfileDTOs.ProfileUpdate;
import com.quantummd.quantumledger.usecase.ProfileUseCase;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Locale;

@Component
public class ProfileCommand implements ChatCommand {
    private static final Logger log = LoggerFactory.getLogger(ProfileCommand.class);
    private final ProfileUseCase profileUseCase;

    public ProfileCommand(ProfileUseCase profileUseCase) {
        this.profileUseCase = profileUseCase;
    }

    @Override
    public String execute(IncomingMessageDTO incoming) {
        String text = incoming.rawText() == null ? "" : incoming.rawText().trim();
        String[] commandParts = text.split("\\s+", 3);
        log.debug("event=command_execution outcome=started command=/perfil channel={}", incoming.channel());

        if (commandParts.length < 2) {
            return showProfile(incoming);
        }

        String subcommand = commandParts[1].toLowerCase(Locale.ROOT);
        String raw = commandParts.length == 3 ? commandParts[2].trim() : "";
        log.debug("event=command_execution outcome=subcommand command=/perfil subcommand={}", subcommand);

        return switch (subcommand) {
            case "config" -> configureInitialProfile(incoming, raw);
            case "nombre" -> updateName(incoming, raw);
            case "corte" -> updatePeriodStartDay(incoming, raw);
            case "presupuesto" -> updateMonthlyBudget(incoming, raw);
            case "ahorro" -> updateSavingsFloor(incoming, raw);
            case "ayuda" -> helpProfile();
            default -> "No reconozco ese subcomando. Usa /perfil ayuda para ver las opciones disponibles.";
        };
    }

    private String showProfile(IncomingMessageDTO incoming) {
        try {
            log.debug("event=profile_command outcome=show_started");
            ProfileResponse profile = profileUseCase.getProfile(
                    incoming.channel(),
                    incoming.externalUserId()
            );

            return formatProfile(profile);
        } catch (IllegalArgumentException exception) {
            log.debug("event=profile_command outcome=rejected action=show reason=business_validation");
            return exception.getMessage();
        }
    }

    private String formatProfile(ProfileResponse profile) {
        return """
                Claro, este es tu perfil financiero actual:

                Nombre: %s
                Inicio de corte: día %s
                Presupuesto mensual: $%s
                Ahorro objetivo: $%s

                Con estos datos puedo ayudarte a leer mejor tu corte, tu presupuesto disponible y tu avance hacia el ahorro.
                """.formatted(
                profile.name(),
                profile.periodStartDay(),
                formatAmount(profile.monthlyBudget()),
                formatAmount(profile.savingsFloor())
        );
    }

    private String formatAmount(BigDecimal value) {
        if (value == null) {
            return "0";
        }

        return value.stripTrailingZeros().toPlainString();
    }

    private String configureInitialProfile(IncomingMessageDTO incoming, String raw) {
        log.debug("event=profile_command outcome=configure_started");
        if (raw.isBlank()) {
            log.debug("event=profile_command outcome=rejected action=configure reason=empty_payload");
            return """
                    Para configurar tu perfil inicial usa:
                    /perfil config [nombre], [día de corte], [presupuesto mensual], [ahorro]

                    Ejemplo:
                    /perfil config Diego, 15, 12000, 3000
                    """;
        }

        String[] parts = raw.split(",", -1);

        if (parts.length != 4) {
            log.debug("event=profile_command outcome=rejected action=configure reason=invalid_field_count fieldCount={}",
                    parts.length);
            return """
                    Para terminar tu configuración inicial usa:
                    /perfil config [nombre], [día de corte], [presupuesto mensual], [ahorro]

                    Ejemplo:
                    /perfil config Diego, 15, 12000, 3000
                    """;
        }

        try {
            profileUseCase.configureInitialProfile(
                    incoming.channel(),
                    incoming.externalUserId(),
                    cleanedText(parts[0]),
                    parseInteger(parts[1]),
                    parseAmount(parts[2]),
                    parseAmount(parts[3])
            );
        } catch (NumberFormatException exception) {
            log.debug("event=profile_command outcome=rejected action=configure reason=invalid_number");
            return "El corte, presupuesto y ahorro deben ser números. Ejemplo: /perfil config Diego, 15, 12000, 3000";
        } catch (IllegalArgumentException exception) {
            log.debug("event=profile_command outcome=rejected action=configure reason=business_validation");
            return exception.getMessage();
        }

        log.debug("event=profile_command outcome=success action=configure");
        return """
                Listo, guardé tu configuración inicial.

                La cuenta Efectivo ya está disponible. Ahora agrega tus bancos o tarjetas con:
                /cuenta nueva [alias], [tipo], [últimos 4 dígitos opcional]

                Usa /ayuda para ver qué más puedes hacer.
                """;
    }

    private String updateName(IncomingMessageDTO incoming, String raw) {
        log.debug("event=profile_command outcome=update_started field=name");
        if (raw.isBlank()) {
            return "Dime el nombre que quieres guardar. Ejemplo: /perfil nombre Diego";
        }

        try {
            profileUseCase.updateProfile(
                    incoming.channel(),
                    incoming.externalUserId(),
                    new ProfileUpdate(cleanedText(raw), null, null, null)
            );
        } catch (IllegalArgumentException exception) {
            log.debug("event=profile_command outcome=rejected action=update field=name reason=business_validation");
            return exception.getMessage();
        }

        return "Listo, actualicé tu nombre a " + cleanedText(raw) + ".";
    }

    private String updatePeriodStartDay(IncomingMessageDTO incoming, String raw) {
        log.debug("event=profile_command outcome=update_started field=periodStartDay");
        if (raw.isBlank()) {
            return "Dime el día de inicio de tu corte. Ejemplo: /perfil corte 15";
        }

        Integer periodStartDay;
        try {
            periodStartDay = parseInteger(raw);
            profileUseCase.updateProfile(
                    incoming.channel(),
                    incoming.externalUserId(),
                    new ProfileUpdate(null, periodStartDay, null, null)
            );
        } catch (NumberFormatException exception) {
            log.debug("event=profile_command outcome=rejected action=update field=periodStartDay reason=invalid_number");
            return "El día de corte debe ser un número entre 1 y 31. Ejemplo: /perfil corte 15";
        } catch (IllegalArgumentException exception) {
            log.debug("event=profile_command outcome=rejected action=update field=periodStartDay reason=business_validation");
            return exception.getMessage();
        }

        return "Listo, tu corte iniciará el día " + periodStartDay + ".";
    }

    private String updateMonthlyBudget(IncomingMessageDTO incoming, String raw) {
        log.debug("event=profile_command outcome=update_started field=monthlyBudget");
        if (raw.isBlank()) {
            return "Dime tu presupuesto mensual. Ejemplo: /perfil presupuesto 12000";
        }

        BigDecimal monthlyBudget;
        try {
            monthlyBudget = parseAmount(raw);
            profileUseCase.updateProfile(
                    incoming.channel(),
                    incoming.externalUserId(),
                    new ProfileUpdate(null, null, monthlyBudget, null)
            );
        } catch (NumberFormatException exception) {
            log.debug("event=profile_command outcome=rejected action=update field=monthlyBudget reason=invalid_number");
            return "El presupuesto mensual debe ser un número. Ejemplo: /perfil presupuesto 12000";
        } catch (IllegalArgumentException exception) {
            log.debug("event=profile_command outcome=rejected action=update field=monthlyBudget reason=business_validation");
            return exception.getMessage();
        }

        return "Listo, tu presupuesto mensual es $" + formatAmount(monthlyBudget) + ".";
    }

    private String updateSavingsFloor(IncomingMessageDTO incoming, String raw) {
        log.debug("event=profile_command outcome=update_started field=savingsFloor");
        if (raw.isBlank()) {
            return "Dime tu ahorro objetivo. Ejemplo: /perfil ahorro 3000";
        }

        BigDecimal savingsFloor;
        try {
            savingsFloor = parseAmount(raw);
            profileUseCase.updateProfile(
                    incoming.channel(),
                    incoming.externalUserId(),
                    new ProfileUpdate(null, null, null, savingsFloor)
            );
        } catch (NumberFormatException exception) {
            log.debug("event=profile_command outcome=rejected action=update field=savingsFloor reason=invalid_number");
            return "El ahorro objetivo debe ser un número. Ejemplo: /perfil ahorro 3000";
        } catch (IllegalArgumentException exception) {
            log.debug("event=profile_command outcome=rejected action=update field=savingsFloor reason=business_validation");
            return exception.getMessage();
        }

        return "Listo, tu ahorro objetivo es $" + formatAmount(savingsFloor) + ".";
    }

    private String cleanedText(String value) {
        return value == null ? "" : value.trim();
    }

    private Integer parseInteger(String value) {
        return Integer.valueOf(cleanedText(value));
    }

    private BigDecimal parseAmount(String value) {
        return new BigDecimal(cleanedText(value));
    }

    private String helpProfile() {
        return """
                Claro, te ayudo con tu perfil. Puedes usar estos comandos:

                /perfil
                Ver nombre, corte, presupuesto y ahorro.

                /perfil config [nombre], [día de corte], [presupuesto mensual], [ahorro]
                Configura tu perfil inicial.

                /perfil nombre [nombre]
                Configura tu nombre.

                /perfil corte [día 1-31]
                Configura el día de inicio del corte.

                /perfil presupuesto [monto]
                Configura tu presupuesto mensual.

                /perfil ahorro [monto]
                Configura tu ahorro objetivo.

                /perfil ayuda
                Te vuelve a mostrar esta guía.
                """;
    }
}
