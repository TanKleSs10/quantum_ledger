package com.quantummd.quantumledger.usecase;

import com.quantummd.quantumledger.entity.AuthorizationStatus;
import com.quantummd.quantumledger.entity.MovementDraft;
import com.quantummd.quantumledger.entity.MovementDraftStatus;
import com.quantummd.quantumledger.entity.NotificationQueueItem;
import com.quantummd.quantumledger.entity.NotificationType;
import com.quantummd.quantumledger.entity.UserChannelIdentity;
import com.quantummd.quantumledger.service.MovementDraftService;
import com.quantummd.quantumledger.service.NotificationQueueService;
import com.quantummd.quantumledger.service.observability.OperationalMetrics;
import com.quantummd.quantumledger.service.outbound.MessageSenderService;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class SendDraftRemindersUseCase {
    private final NotificationQueueService notificationQueueService;
    private final MovementDraftService movementDraftService;
    private final MessageSenderService messageSenderService;
    private final OperationalMetrics metrics;

    public SendDraftRemindersUseCase(
            NotificationQueueService notificationQueueService,
            MovementDraftService movementDraftService,
            MessageSenderService messageSenderService,
            OperationalMetrics metrics
    ) {
        this.notificationQueueService = notificationQueueService;
        this.movementDraftService = movementDraftService;
        this.messageSenderService = messageSenderService;
        this.metrics = metrics;
    }

    public int sendDue(LocalDateTime now) {
        int sent = 0;
        for (NotificationQueueItem item : notificationQueueService.findDue(now)) {
            if (!isEligible(item, now)) {
                notificationQueueService.cancel(item);
                metrics.reminderCancelled();
                continue;
            }

            UserChannelIdentity destination = item.getDestinationIdentity();
            try {
                messageSenderService.send(
                        destination.getChannel(),
                        destination.getExternalId(),
                        reminder(item.getMovementDraft())
                );
                notificationQueueService.markSent(item, now);
                metrics.reminderSent();
                sent++;
            } catch (RuntimeException exception) {
                notificationQueueService.markFailed(item, exception.getClass().getSimpleName());
                metrics.reminderFailed();
            }
        }
        return sent;
    }

    private boolean isEligible(NotificationQueueItem item, LocalDateTime now) {
        MovementDraft draft = item.getMovementDraft();
        UserChannelIdentity destination = item.getDestinationIdentity();
        if (item.getNotificationType() != NotificationType.DRAFT_REMINDER
                || destination.getAuthorizationStatus() != AuthorizationStatus.AUTHORIZED
                || draft.getStatus() != MovementDraftStatus.OPEN) {
            return false;
        }
        if (draft.getExpiresAt().isBefore(now)) {
            movementDraftService.expire(draft);
            return false;
        }
        return true;
    }

    private String reminder(MovementDraft draft) {
        String field = missingField(draft);
        return "Tienes una captura pendiente: " + draft.getShortCode()
                + ".\nContinúa con:\n/pendiente " + draft.getShortCode()
                + ", " + field + ", [valor]"
                + "\n\nConsulta todas con /pendientes.";
    }

    private String missingField(MovementDraft draft) {
        if (draft.getSourceAccount() == null) return "cuenta";
        if (draft.getAmount() == null) return "monto";
        if (draft.getDescription() == null || draft.getDescription().isBlank()) return "descripcion";
        if (draft.getMovementDate() == null) return "fecha";
        return "dato";
    }
}
