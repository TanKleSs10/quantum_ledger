package com.quantummd.quantumledger.controller;

import com.quantummd.quantumledger.dto.IncomingMessageDTO;
import com.quantummd.quantumledger.dto.TelegramUpdateDTO;
import com.quantummd.quantumledger.service.inbound.ChatInboundService;
import com.quantummd.quantumledger.service.outbound.MessageSenderService;
import com.quantummd.quantumledger.support.TextNormalizers;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/webhook")
public class Webhook {

    private final ChatInboundService chatInboundService;
    private final MessageSenderService messageSenderService;

    public Webhook(
            ChatInboundService chatInboundService,
            MessageSenderService messageSenderService
    ) {
        this.chatInboundService = chatInboundService;
        this.messageSenderService = messageSenderService;
    }

    @PostMapping("/telegram")
    public String receive(@RequestBody TelegramUpdateDTO update) {
        IncomingMessageDTO in = null;

        try {
            System.out.println("[Webhook] telegram update received");
            in = toIncomingMessage(update);
            System.out.println("[Webhook] incoming message mapped: channel="
                    + in.channel()
                    + ", externalUserId=" + in.externalUserId()
                    + ", isCommand=" + in.isCommand());
            String res = chatInboundService.receive(in);
            System.out.println("[Webhook] response='" + res + "'");
            System.out.println("[Webhook] sending response to channel="
                    + in.channel()
                    + ", externalUserId=" + in.externalUserId());
            messageSenderService.send(in.channel(), in.externalUserId(), res);
            return "ok";
        } catch (Exception exception) {
            if (in != null) {
                System.out.println("[Webhook] sending generic error response to channel="
                        + in.channel()
                        + ", externalUserId=" + in.externalUserId());
                messageSenderService.send(
                        in.channel(),
                        in.externalUserId(),
                        "Ocurrió un error al procesar tu mensaje. Intenta de nuevo."
                );
            }
            System.out.println("[Webhook] failed to process telegram update. error='" + exception.getMessage() + "'");
            return "fail";
        }
    }

    private IncomingMessageDTO toIncomingMessage(TelegramUpdateDTO update) {
        boolean isCommand = update.message().entities() != null
                && update.message().entities().stream()
                .anyMatch(e -> "bot_command".equals(e.type()));

        return new IncomingMessageDTO(
                TextNormalizers.enumKey("telegram"),
                String.valueOf(update.message().chat().id()),
                update.message().text(),
                isCommand
        );
    }
}
