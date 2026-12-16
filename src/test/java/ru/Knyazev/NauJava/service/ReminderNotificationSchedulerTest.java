package ru.Knyazev.NauJava.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.Knyazev.NauJava.entity.Reminder;
import ru.Knyazev.NauJava.repository.ReminderRepository;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReminderNotificationSchedulerTest {
    @Mock
    private ReminderRepository reminderRepository;

    @Mock
    private MailService mailService;

    private ReminderNotificationScheduler scheduler;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-15T05:00:00Z"), ZoneId.of("Asia/Yekaterinburg"));
        scheduler = new ReminderNotificationScheduler(reminderRepository, mailService, clock);
    }

    @Test
    void dispatchSendsEmailForEveryDueReminder() {
        LocalDateTime expectedNow = LocalDateTime.of(2026, 12, 15, 10, 0);
        Reminder first = Reminder.builder().id(1L).message("Первое").build();
        Reminder second = Reminder.builder().id(2L).message("Второе").build();
        when(reminderRepository.findByRemindAtLessThanEqualAndEmailSentFalse(expectedNow))
                .thenReturn(List.of(first, second));

        scheduler.dispatchDueReminders();

        verify(reminderRepository).findByRemindAtLessThanEqualAndEmailSentFalse(expectedNow);
        verify(mailService).sendReminderEmail(1L);
        verify(mailService).sendReminderEmail(2L);
    }

    @Test
    void dispatchDoesNothingWhenNoRemindersDue() {
        LocalDateTime expectedNow = LocalDateTime.of(2026, 12, 15, 10, 0);
        when(reminderRepository.findByRemindAtLessThanEqualAndEmailSentFalse(expectedNow))
                .thenReturn(List.of());

        scheduler.dispatchDueReminders();

        verify(reminderRepository).findByRemindAtLessThanEqualAndEmailSentFalse(expectedNow);
        verifyNoInteractions(mailService);
    }
}
