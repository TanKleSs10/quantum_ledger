package com.quantummd.quantumledger.service.command;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.quantummd.quantumledger.dto.ChatDTOs.IncomingMessageDTO;
import com.quantummd.quantumledger.entity.Account;
import com.quantummd.quantumledger.entity.AccountType;
import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.support.TextNormalizers;
import com.quantummd.quantumledger.usecase.AccountUseCase;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;


@Component
public class AccountCommand implements ChatCommand {
    private static final Logger log = LoggerFactory.getLogger(AccountCommand.class);
    private final AccountUseCase accountUseCase;

    public AccountCommand(AccountUseCase accountUseCase) {
        this.accountUseCase = accountUseCase;
    }

    @Override
    public String execute(IncomingMessageDTO incoming) {
        String text = incoming.rawText() == null ? "" : incoming.rawText().trim();
        String[] commandParts = text.split("\\s+", 3);
        log.debug("event=command_execution outcome=started command=/cuenta channel={}", incoming.channel());

        if (commandParts.length < 2 || commandParts.length > 3) {
            log.debug("event=command_execution outcome=help command=/cuenta");
            return helpAccount();
        }

        String subcommand = commandParts[1].toLowerCase(Locale.ROOT);
        String raw = commandParts.length == 3 ? commandParts[2].trim() : "";
        log.debug("event=command_execution outcome=subcommand command=/cuenta subcommand={}", subcommand);

        IncomingMessageDTO newIn = new IncomingMessageDTO(
                incoming.channel(),
                incoming.externalUserId(),
                raw,
                true
        );

        return switch (subcommand) {
            case "nueva" -> newAccount(newIn);
            case "lista" -> showAccounts(newIn);
            case "eliminar" -> deleteAccount(newIn);
            case "ayuda" -> helpAccount();

            default -> "No reconozco ese subcomando. Usa /cuenta ayuda para ver las opciones disponibles.";
        };
    }

    private String helpAccount (){
        return """
                Claro, te ayudo con tus cuentas. Puedes usar estos comandos:

                La cuenta Efectivo se crea automáticamente con tu perfil.
                Agrega aquí tus cuentas bancarias, tarjetas y cuentas de ahorro antes de registrar movimientos.

                /cuenta nueva [alias], [tipo], [últimos 4 dígitos opcional]
                Crea una cuenta nueva para que puedas registrar tus movimientos ahí.
                Tipos disponibles: efectivo, debito, ahorro, nomina, crédito.
                Ejemplos:
                /cuenta nueva bbva, debito, 1234
                /cuenta nueva nu, crédito, 5678

                /cuenta lista
                Te muestra tus cuentas activas.

                /cuenta eliminar [alias]
                Desactiva una cuenta cuando ya no la uses. No te preocupes, tu historial se conserva.

                /cuenta ayuda
                Te vuelve a mostrar esta guía cuando necesites recordar la sintaxis.
                """;
    }

    private String newAccount(IncomingMessageDTO in){
        log.debug("event=account_command outcome=create_started");
        String[] parts = in.rawText().split(",", -1);

        if (parts.length < 2) {
            log.debug("event=account_command outcome=rejected action=create reason=missing_fields");
            return """
                    Formato inválido.
                    Usa: /cuenta nueva [alias], [tipo], [últimos 4 dígitos opcional]
                    Ejemplo: /cuenta nueva bbva, debito o /cuenta nueva bbva, debito, 1234.
                   """;
        }

        if (parts.length > 3) {
            log.debug("event=account_command outcome=rejected action=create reason=too_many_fields fieldCount={}",
                    parts.length);
            return "Formato inválido. Usa máximo 3 datos separados por coma: alias, tipo y últimos 4 dígitos opcional";
        }

        String alias = parts[0].trim();
        if (alias.isBlank()) {
            log.debug("event=account_command outcome=rejected action=create reason=blank_alias");
            return "El alias de la cuenta es obligatorio.";
        }

        AccountType accountType;
        try {
            accountType = AccountType.valueOf(TextNormalizers.cleanEnumKey(parts[1]));
        } catch (IllegalArgumentException exception) {
            log.debug("event=account_command outcome=rejected action=create reason=invalid_type");
            return "Tipo de cuenta inválido. Usa: efectivo, debito, ahorro, nomina o crédito.";
        }

        String lastDigits = parts.length == 3 && !parts[2].trim().isEmpty()
                ? parts[2].trim()
                : null;

        if (lastDigits != null && !lastDigits.matches("\\d{4}")) {
            return "Los últimos dígitos deben contener exactamente 4 números.";
        }

        Channel channel = in.channel();

        try {
            accountUseCase.createAccount(
                    channel,
                    in.externalUserId(),
                    alias,
                    accountType,
                    lastDigits,
                    null
            );
        } catch (IllegalArgumentException exception) {
            log.debug("event=account_command outcome=rejected action=create reason=business_validation");
            return exception.getMessage();
        }

        log.debug("event=account_command outcome=success action=create");
        return "Cuenta creada: " + alias;
    }

    private String showAccounts(IncomingMessageDTO in){
        log.debug("event=account_command outcome=list_started");
        Channel channel = in.channel();
        List<Account> accounts;

        try {
            accounts = accountUseCase.listActiveAccounts(channel, in.externalUserId());
        } catch (IllegalArgumentException exception) {
            log.debug("event=account_command outcome=rejected action=list reason=business_validation");
            return exception.getMessage();
        }

        if (accounts.isEmpty()) {
            log.debug("event=account_command outcome=success action=list count=0");
            return """
                    No tienes cuentas registradas.
                    Crea una con: /cuenta nueva [alias], [tipo]
                    """;
        }

        StringBuilder response = new StringBuilder("Tus cuentas activas:");
        log.debug("event=account_command outcome=success action=list count={}", accounts.size());
        for (Account account : accounts) {
            String alias = account.getAlias();
            response.append("\n- ")
                    .append(displayAlias(alias));
        }

        return response.toString();
    }

    private String displayAlias(String alias) {
        String[] words = alias.split("\\s+");
        StringBuilder display = new StringBuilder();

        for (String word : words) {
            if (word.isBlank()) {
                continue;
            }

            if (!display.isEmpty()) {
                display.append(" ");
            }

            display.append(word.substring(0, 1).toUpperCase(Locale.ROOT));
            if (word.length() > 1) {
                display.append(word.substring(1));
            }
        }

        return display.toString();
    }

    private String deleteAccount(IncomingMessageDTO in){
        log.debug("event=account_command outcome=deactivate_started");
        String alias = in.rawText().trim();
        if (alias.isBlank()) {
            log.debug("event=account_command outcome=rejected action=deactivate reason=blank_alias");
            return "Dime qué cuenta quieres eliminar. Ejemplo: /cuenta eliminar efectivo";
        }

        Channel channel = in.channel();

        try {
            accountUseCase.deactivateAccount(channel, in.externalUserId(), alias);
        } catch (IllegalArgumentException exception) {
            log.debug("event=account_command outcome=rejected action=deactivate reason=business_validation");
            return exception.getMessage();
        }

        log.debug("event=account_command outcome=success action=deactivate");
        return "Listo, desactivé la cuenta: " + alias;
    }
}
