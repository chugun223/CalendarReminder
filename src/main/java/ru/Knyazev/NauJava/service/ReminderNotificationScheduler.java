package ru.Knyazev.NauJava.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import ru.Knyazev.NauJava.entity.Reminder;
import ru.Knyazev.NauJava.repository.ReminderRepository;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
public class ReminderNotificationScheduler {
    private final ReminderRepository reminderRepository;
    private final MailService mailService;

    public ReminderNotificationScheduler(ReminderRepository reminderRepository, MailService mailService) {
        this.reminderRepository = reminderRepository;
        this.mailService = mailService;
    }

    @Scheduled(fixedDelayString = "60000", initialDelayString = "10000")
    public void dispatchDueReminders() {
        List<Reminder> dueReminders = reminderRepository.findByRemindAtLessThanEqualAndEmailSentFalse(LocalDateTime.now());

        if (dueReminders.isEmpty()) {
            return;
        }

        log.info("Найдено {} напоминаний для отправки по email", dueReminders.size());
        for (Reminder reminder : dueReminders) {
            mailService.sendReminderEmail(reminder.getId());
        }
    }
}
