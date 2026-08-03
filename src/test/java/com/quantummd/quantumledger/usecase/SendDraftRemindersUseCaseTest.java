package com.quantummd.quantumledger.usecase;

import com.quantummd.quantumledger.entity.AuthorizationStatus;
import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.entity.MovementDraft;
import com.quantummd.quantumledger.entity.MovementDraftStatus;
import com.quantummd.quantumledger.entity.NotificationQueueItem;
import com.quantummd.quantumledger.entity.NotificationType;
import com.quantummd.quantumledger.entity.UserChannelIdentity;
import com.quantummd.quantumledger.service.MovementDraftService;
import com.quantummd.quantumledger.service.NotificationQueueService;
import com.quantummd.quantumledger.service.observability.OperationalMetrics;
import com.quantummd.quantumledger.service.outbound.MessageSenderService;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SendDraftRemindersUseCaseTest {
    private final NotificationQueueService queueService = mock(NotificationQueueService.class);
    private final MovementDraftService draftService = mock(MovementDraftService.class);
    private final MessageSenderService senderService = mock(MessageSenderService.class);
    private final OperationalMetrics metrics = mock(OperationalMetrics.class);
    private final SendDraftRemindersUseCase useCase =
            new SendDraftRemindersUseCase(queueService, draftService, senderService, metrics);

    @Test
    void sendsReminderForAuthorizedOpenDraft() {
        LocalDateTime now = LocalDateTime.of(2026, 8, 3, 12, 0);
        NotificationQueueItem item = reminder(AuthorizationStatus.AUTHORIZED, now.plusDays(1));
        when(queueService.findDue(now)).thenReturn(List.of(item));

        int sent = useCase.sendDue(now);

        assertThat(sent).isEqualTo(1);
        verify(senderService).send(
                eq(Channel.TELEGRAM),
                eq("chat-id"),
                contains("/pendiente ABC12, cuenta, [valor]")
        );
        verify(queueService).markSent(item, now);
    }

    @Test
    void cancelsReminderWhenIdentityIsRevoked() {
        LocalDateTime now = LocalDateTime.of(2026, 8, 3, 12, 0);
        NotificationQueueItem item = reminder(AuthorizationStatus.REVOKED, now.plusDays(1));
        when(queueService.findDue(now)).thenReturn(List.of(item));

        int sent = useCase.sendDue(now);

        assertThat(sent).isZero();
        verify(queueService).cancel(item);
        verify(senderService, never()).send(org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    private NotificationQueueItem reminder(AuthorizationStatus authorizationStatus, LocalDateTime expiresAt) {
        MovementDraft draft = new MovementDraft();
        draft.setShortCode("ABC12");
        draft.setStatus(MovementDraftStatus.OPEN);
        draft.setExpiresAt(expiresAt);

        UserChannelIdentity identity = new UserChannelIdentity();
        identity.setChannel(Channel.TELEGRAM);
        identity.setExternalId("chat-id");
        identity.setAuthorizationStatus(authorizationStatus);

        NotificationQueueItem item = new NotificationQueueItem();
        item.setMovementDraft(draft);
        item.setDestinationIdentity(identity);
        item.setNotificationType(NotificationType.DRAFT_REMINDER);
        return item;
    }
}
