package com.quantummd.quantumledger.service.scheduling;

import com.quantummd.quantumledger.usecase.SendDraftRemindersUseCase;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class DraftReminderScheduler {
    private final SendDraftRemindersUseCase sendDraftRemindersUseCase;

    public DraftReminderScheduler(SendDraftRemindersUseCase sendDraftRemindersUseCase) {
        this.sendDraftRemindersUseCase = sendDraftRemindersUseCase;
    }

    @Scheduled(
            initialDelayString = "${notifications.draft-reminder.initial-delay-ms:60000}",
            fixedDelayString = "${notifications.draft-reminder.poll-delay-ms:60000}"
    )
    public void sendDueReminders() {
        int sent = sendDraftRemindersUseCase.sendDue(LocalDateTime.now());
        if (sent > 0) {
            System.out.println("[DraftReminderScheduler] reminders sent=" + sent);
        }
    }
}
