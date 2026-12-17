package ru.Knyazev.NauJava.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.Knyazev.NauJava.entity.Event;
import ru.Knyazev.NauJava.entity.Reminder;
import ru.Knyazev.NauJava.entity.User;
import ru.Knyazev.NauJava.repository.ReminderRepository;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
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
        Clock clock = Clock.fixed(Instant.parse("2026-12-15T05:00:00Z"), ZoneOffset.UTC);
        scheduler = new ReminderNotificationScheduler(reminderRepository, mailService, clock);
    }

    @Test
    void dispatchSendsEmailOnlyForDueRemindersInTheirUserTimezones() {
        LocalDateTime wallTime = LocalDateTime.of(2026, 12, 15, 9, 30);
        Reminder dueInYekaterinburg = reminder(1L, "Asia/Yekaterinburg", wallTime);
        Reminder futureInYekaterinburg = reminder(2L, "Asia/Yekaterinburg", wallTime.plusHours(1));
        Reminder notDueInMoscow = reminder(3L, "Europe/Moscow", wallTime);

        when(reminderRepository.findUnsentWithEventAndUser())
                .thenReturn(List.of(dueInYekaterinburg, futureInYekaterinburg, notDueInMoscow));

        scheduler.dispatchDueReminders();

        verify(reminderRepository).findUnsentWithEventAndUser();
        verify(mailService).sendReminderEmail(1L);
        verify(mailService, never()).sendReminderEmail(2L);
        verify(mailService, never()).sendReminderEmail(3L);
        verifyNoMoreInteractions(mailService);
    }

    @Test
    void dispatchDoesNothingWhenNoRemindersUnsent() {
        when(reminderRepository.findUnsentWithEventAndUser()).thenReturn(List.of());

        scheduler.dispatchDueReminders();

        verify(reminderRepository).findUnsentWithEventAndUser();
        verifyNoInteractions(mailService);
    }

    private Reminder reminder(long id, String timezone, LocalDateTime remindAt) {
        User user = User.builder().timezone(timezone).build();
        Event event = Event.builder().title("Событие " + id).user(user).build();
        return Reminder.builder()
                .id(id)
                .event(event)
                .remindAt(remindAt)
                .message("Напоминание " + id)
                .build();
    }
}
