package ru.Knyazev.NauJava.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import ru.Knyazev.NauJava.entity.Reminder;
import ru.Knyazev.NauJava.repository.ReminderRepository;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

@Slf4j
@Component
@ConditionalOnProperty(name = "app.mail.dispatch.enabled", havingValue = "true", matchIfMissing = true)
public class ReminderNotificationScheduler {
    private final ReminderRepository reminderRepository;
    private final MailService mailService;
    private final Clock clock;

    public ReminderNotificationScheduler(ReminderRepository reminderRepository, MailService mailService, Clock clock) {
        this.reminderRepository = reminderRepository;
        this.mailService = mailService;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "10000", initialDelayString = "10000")
    public void dispatchDueReminders() {
        Instant now = clock.instant();
        List<Reminder> dueReminders = reminderRepository.findUnsentWithEventAndUser().stream()
                .filter(reminder -> isDue(reminder, now))
                .toList();

        if (dueReminders.isEmpty()) {
            return;
        }

        log.info("Найдено {} напоминаний для отправки по email", dueReminders.size());
        for (Reminder reminder : dueReminders) {
            mailService.sendReminderEmail(reminder.getId());
        }
    }

    private boolean isDue(Reminder reminder, Instant now) {
        ZoneId zone = ZoneId.of(reminder.getEvent().getUser().getTimezone());
        return !reminder.getRemindAt().atZone(zone).toInstant().isAfter(now);
    }
}
