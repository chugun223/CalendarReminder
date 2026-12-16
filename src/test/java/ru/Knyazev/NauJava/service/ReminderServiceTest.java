package ru.Knyazev.NauJava.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.Knyazev.NauJava.dto.request.ReminderRequest;
import ru.Knyazev.NauJava.entity.Event;
import ru.Knyazev.NauJava.entity.Reminder;
import ru.Knyazev.NauJava.exception.NotFoundException;
import ru.Knyazev.NauJava.repository.ReminderRepository;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReminderServiceTest {
    @Mock
    private ReminderRepository reminderRepository;

    @Mock
    private EventService eventService;

    private ReminderService reminderService;
    private Event event;

    @BeforeEach
    void setUp() {
        reminderService = new ReminderService(reminderRepository, eventService);
        event = Event.builder().id(10L).title("Встреча").build();
    }

    @Test
    void getByEventChecksOwnerAndReturnsReminders() {
        List<Reminder> reminders = List.of(Reminder.builder().id(1L).event(event).build());
        when(eventService.getById(10L)).thenReturn(event);
        when(reminderRepository.findByEventIdOrderByRemindAtAsc(10L)).thenReturn(reminders);

        List<Reminder> result = reminderService.getByEvent(10L);

        assertSame(reminders, result);
        verify(eventService).getById(10L);
        verify(reminderRepository).findByEventIdOrderByRemindAtAsc(10L);
    }

    @Test
    void createTrimsMessageAndSavesReminder() {
        LocalDateTime remindAt = LocalDateTime.of(2026, 12, 20, 9, 30);
        ReminderRequest request = ReminderRequest.builder()
                .remindAt(remindAt)
                .message("  Пора на встречу  ")
                .build();
        when(eventService.getById(10L)).thenReturn(event);
        when(reminderRepository.save(any(Reminder.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Reminder saved = reminderService.create(10L, request);

        assertSame(event, saved.getEvent());
        assertEquals(remindAt, saved.getRemindAt());
        assertEquals("Пора на встречу", saved.getMessage());
        assertFalse(saved.isEmailSent());
        assertFalse(saved.isBrowserNotified());
        verify(reminderRepository).save(saved);
    }

    @Test
    void updateChangesFieldsAndResetsNotificationFlags() {
        LocalDateTime newRemindAt = LocalDateTime.of(2026, 12, 21, 9, 0);
        Reminder reminder = Reminder.builder()
                .id(7L)
                .event(event)
                .remindAt(LocalDateTime.of(2026, 12, 20, 9, 30))
                .message("Старый текст")
                .emailSent(true)
                .browserNotified(true)
                .build();
        ReminderRequest request = ReminderRequest.builder()
                .remindAt(newRemindAt)
                .message("  Новый текст  ")
                .build();
        when(eventService.getById(10L)).thenReturn(event);
        when(reminderRepository.findByIdAndEventId(7L, 10L)).thenReturn(reminder);
        when(reminderRepository.save(any(Reminder.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Reminder updated = reminderService.update(10L, 7L, request);

        assertEquals(newRemindAt, updated.getRemindAt());
        assertEquals("Новый текст", updated.getMessage());
        assertFalse(updated.isEmailSent());
        assertFalse(updated.isBrowserNotified());
        verify(reminderRepository).save(reminder);
    }

    @Test
    void updateThrowsNotFoundWhenReminderMissing() {
        ReminderRequest request = ReminderRequest.builder()
                .remindAt(LocalDateTime.of(2026, 12, 21, 9, 0))
                .message("Текст")
                .build();
        when(eventService.getById(10L)).thenReturn(event);
        when(reminderRepository.findByIdAndEventId(99L, 10L)).thenReturn(null);

        NotFoundException exception = assertThrows(NotFoundException.class,
                () -> reminderService.update(10L, 99L, request));

        assertEquals("Напоминание не найдено", exception.getMessage());
        verify(reminderRepository, never()).save(any(Reminder.class));
    }

    @Test
    void deleteRemovesOwnReminder() {
        Reminder reminder = Reminder.builder().id(7L).event(event).build();
        when(eventService.getById(10L)).thenReturn(event);
        when(reminderRepository.findByIdAndEventId(7L, 10L)).thenReturn(reminder);

        reminderService.delete(10L, 7L);

        verify(reminderRepository).delete(reminder);
    }

    @Test
    void deleteThrowsNotFoundWhenReminderMissing() {
        when(eventService.getById(10L)).thenReturn(event);
        when(reminderRepository.findByIdAndEventId(99L, 10L)).thenReturn(null);

        assertThrows(NotFoundException.class, () -> reminderService.delete(10L, 99L));

        verify(reminderRepository, never()).delete(any(Reminder.class));
    }

    @Test
    void getByEventPropagatesNotFoundForForeignEvent() {
        when(eventService.getById(99L)).thenThrow(new NotFoundException("Событие не найдено"));

        NotFoundException exception = assertThrows(NotFoundException.class,
                () -> reminderService.getByEvent(99L));

        assertEquals("Событие не найдено", exception.getMessage());
        verifyNoInteractions(reminderRepository);
    }
}
