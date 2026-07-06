package com.quantummd.quantumledger.service.command;

import com.quantummd.quantumledger.dto.IncomingMessageDTO;
import com.quantummd.quantumledger.entity.Account;
import com.quantummd.quantumledger.entity.AccountType;
import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.service.AccountService;
import com.quantummd.quantumledger.support.TextNormalizers;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;


@Component
public class AccountCommand implements ChatCommand {
    private final AccountService accountService;

    public AccountCommand(AccountService accountService) {
        this.accountService = accountService;
    }

    @Override
    public String execute(IncomingMessageDTO incoming) {
        String text = incoming.rawText() == null ? "" : incoming.rawText().trim();
        String[] commandParts = text.split("\\s+", 3);

        if (commandParts.length < 2) {
            return helpAccount();
        }

        String subcommand = commandParts[1].toLowerCase(Locale.ROOT);
        String raw = commandParts.length == 3 ? commandParts[2].trim() : "";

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

                /cuenta nueva [alias], [tipo], [alias corto opcional]
                Crea una cuenta nueva para que puedas registrar tus movimientos ahí.
                Tipos disponibles: efectivo, debito, ahorro, nomina, credito.
                Ejemplos:
                /cuenta nueva efectivo, efectivo
                /cuenta nueva bbva, debito, bb

                /cuenta lista
                Te muestra tus cuentas activas y cuánto llevas gastado en el corte actual.

                /cuenta eliminar [alias]
                Desactiva una cuenta cuando ya no la uses. No te preocupes, tu historial se conserva.

                /cuenta ayuda
                Te vuelve a mostrar esta guía cuando necesites recordar la sintaxis.
                """;
    }

    private String newAccount(IncomingMessageDTO in){
        String[] parts = in.rawText().split(",", -1);

        if (parts.length < 2) {
            return """
                    Formato inválido.
                    Usa: /cuenta nueva [alias], [tipo], [alias corto opcional]
                    Ejemplo: /cuenta nueva bbva, debito, bb
                    """;
        }

        if (parts.length > 3) {
            return "Formato inválido. Usa máximo 3 datos separados por coma: alias, tipo, alias corto.";
        }

        String alias = parts[0].trim();
        if (alias.isBlank()) {
            return "El alias de la cuenta es obligatorio.";
        }

        AccountType accountType;
        try {
            accountType = AccountType.valueOf(TextNormalizers.cleanEnumKey(parts[1]));
        } catch (IllegalArgumentException exception) {
            return "Tipo de cuenta inválido. Usa: efectivo, debito, ahorro, nomina o credito.";
        }

        Channel channel = Channel.valueOf(in.channel());

        try {
            accountService.createAccount(
                    channel,
                    in.externalUserId(),
                    alias,
                    accountType,
                    null,
                    null
            );
        } catch (IllegalArgumentException exception) {
            return exception.getMessage();
        }

        return "Cuenta creada: " + alias;
    }

    private String showAccounts(IncomingMessageDTO in){
        Channel channel = Channel.valueOf(in.channel());
        List<Account> accounts;

        try {
            accounts = accountService.listActiveAccounts(channel, in.externalUserId());
        } catch (IllegalArgumentException exception) {
            return exception.getMessage();
        }

        if (accounts.isEmpty()) {
            return """
                    No tienes cuentas registradas.
                    Crea una con: /cuenta nueva [alias], [tipo]
                    """;
        }

        StringBuilder response = new StringBuilder("Tus cuentas (corte actual):");
        for (Account account : accounts) {
            String alias = account.getAlias();
            response.append("\n- ")
                    .append(displayAlias(alias))
                    .append(" (")
                    .append(shortAlias(alias))
                    .append(") ")
                    .append("$0 gastados");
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

            if (display.length() > 0) {
                display.append(" ");
            }

            display.append(word.substring(0, 1).toUpperCase(Locale.ROOT));
            if (word.length() > 1) {
                display.append(word.substring(1));
            }
        }

        return display.toString();
    }

    private String shortAlias(String alias) {
        String firstWord = alias.trim().split("\\s+")[0];

        return firstWord.length() <= 2
                ? firstWord
                : firstWord.substring(0, 2);
    }

    private String deleteAccount(IncomingMessageDTO in){
        String alias = in.rawText().trim();
        if (alias.isBlank()) {
            return "Dime qué cuenta quieres eliminar. Ejemplo: /cuenta eliminar efectivo";
        }

        Channel channel = Channel.valueOf(in.channel());

        try {
            accountService.deactivateAccount(channel, in.externalUserId(), alias);
        } catch (IllegalArgumentException exception) {
            return exception.getMessage();
        }

        return "Listo, desactivé la cuenta: " + alias;
    }
}
