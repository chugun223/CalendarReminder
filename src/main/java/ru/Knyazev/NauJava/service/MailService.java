package ru.Knyazev.NauJava.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.Knyazev.NauJava.entity.Event;
import ru.Knyazev.NauJava.entity.Reminder;
import ru.Knyazev.NauJava.entity.User;
import ru.Knyazev.NauJava.repository.ReminderRepository;

@Slf4j
@Service
public class MailService {

    private final JavaMailSender mailSender;
    private final ReminderRepository reminderRepository;
    private final String from;

    public MailService(JavaMailSender mailSender,
                       ReminderRepository reminderRepository,
                       @Value("${app.mail.from:calendar-reminder@example.com}") String from) {
        this.mailSender = mailSender;
        this.reminderRepository = reminderRepository;
        this.from = from;
    }

    @Async
    @Transactional
    public void sendReminderEmail(Long reminderId) {
        Reminder reminder = reminderRepository.findById(reminderId).orElse(null);

        if (reminder == null) {
            log.warn("Напоминание {} не найдено, письмо не отправлено", reminderId);
            return;
        }
        if (reminder.isEmailSent()) {
            log.info("Напоминание {} уже отправлено по email", reminderId);
            return;
        }

        Event event = reminder.getEvent();
        User user = event != null ? event.getUser() : null;

        if (event == null || user == null) {
            log.warn("Для напоминания {} не найдены событие или пользователь", reminderId);
            return;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(user.getEmail());
            message.setSubject("Напоминание: " + event.getTitle());
            message.setText(buildBody(user, event, reminder));

            mailSender.send(message);

            reminder.setEmailSent(true);
            reminderRepository.save(reminder);

            log.info("Напоминание {} отправлено на email {}", reminderId, user.getEmail());
        } catch (Exception exception) {
            log.error("Не удалось отправить напоминание {} на email {}: {}",
                    reminderId, user.getEmail(), exception.getMessage(), exception);
        }
    }

    private String buildBody(User user, Event event, Reminder reminder) {
        return String.format("""
                Здравствуйте, %s!

                Напоминание: %s

                Событие: %s
                Дата и время: %s

                CalendarReminder
                """,
                user.getUsername(),
                reminder.getMessage(),
                event.getTitle(),
                event.getEventDateTime()
        );
    }
}
