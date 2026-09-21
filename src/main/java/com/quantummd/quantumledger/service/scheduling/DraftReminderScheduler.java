package com.quantummd.quantumledger.service.scheduling;

import com.quantummd.quantumledger.usecase.SendDraftRemindersUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class DraftReminderScheduler {
    private static final Logger log = LoggerFactory.getLogger(DraftReminderScheduler.class);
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
            log.info("event=draft_reminders outcome=sent count={}", sent);
        }
    }
}
