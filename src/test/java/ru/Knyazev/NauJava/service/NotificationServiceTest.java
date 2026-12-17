package ru.Knyazev.NauJava.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.Knyazev.NauJava.dto.mapper.DtoMapper;
import ru.Knyazev.NauJava.dto.response.PendingNotificationResponse;
import ru.Knyazev.NauJava.entity.Event;
import ru.Knyazev.NauJava.entity.Reminder;
import ru.Knyazev.NauJava.entity.User;
import ru.Knyazev.NauJava.exception.NotFoundException;
import ru.Knyazev.NauJava.repository.ReminderRepository;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {
    @Mock
    private ReminderRepository reminderRepository;

    @Mock
    private UserService userService;

    private NotificationService notificationService;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-15T05:00:00Z"), ZoneOffset.UTC);
        notificationService = new NotificationService(reminderRepository, userService, new DtoMapper(), clock);
    }

    @Test
    void getPendingReturnsMappedRemindersForCurrentUserWithConfiguredClock() {
        User user = createUser();
        Reminder reminder = createReminder(user);
        LocalDateTime expectedNow = LocalDateTime.of(2026, 12, 15, 10, 0);

        when(userService.getCurrentUser()).thenReturn(user);
        when(reminderRepository.findPendingForUser(1L, expectedNow)).thenReturn(List.of(reminder));

        List<PendingNotificationResponse> pending = notificationService.getPending();

        assertEquals(1, pending.size());
        PendingNotificationResponse response = pending.getFirst();
        assertEquals(3L, response.getReminderId());
        assertEquals(2L, response.getEventId());
        assertEquals("Встреча с командой", response.getEventTitle());
        assertEquals("Пора на встречу", response.getMessage());
        assertEquals(reminder.getRemindAt(), response.getRemindAt());
        assertEquals(reminder.getEvent().getEventDateTime(), response.getEventDateTime());
        verify(reminderRepository).findPendingForUser(1L, expectedNow);
    }

    @Test
    void acknowledgeMarksReminderAsNotified() {
        User user = createUser();
        Reminder reminder = createReminder(user);

        when(userService.getCurrentUser()).thenReturn(user);
        when(reminderRepository.findByIdAndEventUserId(3L, 1L)).thenReturn(reminder);

        notificationService.acknowledge(3L);

        assertTrue(reminder.isBrowserNotified());
        verify(reminderRepository).save(reminder);
    }

    @Test
    void acknowledgeThrowsWhenReminderNotFound() {
        User user = createUser();

        when(userService.getCurrentUser()).thenReturn(user);
        when(reminderRepository.findByIdAndEventUserId(999L, 1L)).thenReturn(null);

        NotFoundException exception = assertThrows(NotFoundException.class,
                () -> notificationService.acknowledge(999L));

        assertEquals("Напоминание не найдено", exception.getMessage());
        verify(reminderRepository, never()).save(any(Reminder.class));
    }

    private User createUser() {
        return User.builder()
                .id(1L)
                .username("ivanov")
                .email("ivanov@example.com")
                .timezone("Asia/Yekaterinburg")
                .build();
    }

    private Reminder createReminder(User user) {
        Event event = Event.builder()
                .id(2L)
                .title("Встреча с командой")
                .user(user)
                .eventDateTime(LocalDateTime.of(2026, 12, 15, 10, 0))
                .build();

        Reminder reminder = Reminder.builder()
                .id(3L)
                .event(event)
                .remindAt(LocalDateTime.of(2026, 12, 15, 9, 30))
                .message("Пора на встречу")
                .build();

        assertFalse(reminder.isBrowserNotified());
        return reminder;
    }
}
