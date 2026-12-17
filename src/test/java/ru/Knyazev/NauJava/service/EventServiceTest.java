package ru.Knyazev.NauJava.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.Knyazev.NauJava.dto.request.EventRequest;
import ru.Knyazev.NauJava.entity.Event;
import ru.Knyazev.NauJava.entity.Reminder;
import ru.Knyazev.NauJava.entity.User;
import ru.Knyazev.NauJava.exception.NotFoundException;
import ru.Knyazev.NauJava.exception.ValidationException;
import ru.Knyazev.NauJava.repository.EventRepository;
import ru.Knyazev.NauJava.repository.ReminderRepository;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EventServiceTest {
    @Mock
    private EventRepository eventRepository;

    @Mock
    private ReminderRepository reminderRepository;

    @Mock
    private UserService userService;

    private EventService eventService;
    private User user;

    @BeforeEach
    void setUp() {
        eventService = new EventService(eventRepository, reminderRepository, userService);
        user = User.builder().id(1L).username("ivanov").build();
    }

    @Test
    void createTrimsTitleAndSavesEventForCurrentUser() {
        LocalDateTime eventDateTime = LocalDateTime.of(2026, 12, 20, 10, 0);
        EventRequest request = EventRequest.builder()
                .title("  Встреча  ")
                .description("Описание")
                .eventDateTime(eventDateTime)
                .build();
        when(userService.getCurrentUser()).thenReturn(user);
        when(eventRepository.save(any(Event.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Event saved = eventService.create(request);

        assertEquals("Встреча", saved.getTitle());
        assertEquals("Описание", saved.getDescription());
        assertEquals(eventDateTime, saved.getEventDateTime());
        assertSame(user, saved.getUser());
        verify(eventRepository).save(saved);

        ArgumentCaptor<Reminder> reminderCaptor = ArgumentCaptor.forClass(Reminder.class);
        verify(reminderRepository).save(reminderCaptor.capture());
        Reminder reminder = reminderCaptor.getValue();
        assertSame(saved, reminder.getEvent());
        assertEquals(eventDateTime, reminder.getRemindAt());
        assertEquals("Встреча", reminder.getMessage());
        assertFalse(reminder.isEmailSent());
        assertFalse(reminder.isBrowserNotified());
    }

    @Test
    void getAllWithoutFiltersUsesFullRange() {
        when(userService.getCurrentUser()).thenReturn(user);
        List<Event> events = List.of(Event.builder().id(1L).title("Встреча").build());
        when(eventRepository.search(1L, "", LocalDateTime.of(1900, 1, 1, 0, 0),
                LocalDateTime.of(2999, 12, 31, 23, 59, 59))).thenReturn(events);

        List<Event> result = eventService.getAll(null, null, null);

        assertSame(events, result);
        verify(eventRepository).search(1L, "", LocalDateTime.of(1900, 1, 1, 0, 0),
                LocalDateTime.of(2999, 12, 31, 23, 59, 59));
    }

    @Test
    void getAllPassesTrimmedTitleAndDateRange() {
        LocalDateTime from = LocalDateTime.of(2026, 12, 1, 0, 0);
        LocalDateTime to = LocalDateTime.of(2026, 12, 31, 23, 59);
        when(userService.getCurrentUser()).thenReturn(user);
        List<Event> events = List.of(Event.builder().id(2L).title("Созвон").build());
        when(eventRepository.search(1L, "Созвон", from, to)).thenReturn(events);

        List<Event> result = eventService.getAll("  Созвон  ", from, to);

        assertSame(events, result);
        verify(eventRepository).search(1L, "Созвон", from, to);
    }

    @Test
    void getAllThrowsValidationWhenFromAfterTo() {
        when(userService.getCurrentUser()).thenReturn(user);
        LocalDateTime from = LocalDateTime.of(2026, 12, 31, 0, 0);
        LocalDateTime to = LocalDateTime.of(2026, 12, 1, 0, 0);

        ValidationException exception = assertThrows(ValidationException.class,
                () -> eventService.getAll(null, from, to));

        assertEquals("Начальная дата не может быть позже конечной", exception.getMessage());
        verify(eventRepository, never()).search(any(), any(), any(), any());
    }

    @Test
    void getByIdReturnsOwnEvent() {
        Event event = Event.builder().id(5L).user(user).title("Встреча").build();
        when(userService.getCurrentUser()).thenReturn(user);
        when(eventRepository.findByIdAndUserId(5L, 1L)).thenReturn(event);

        assertSame(event, eventService.getById(5L));
    }

    @Test
    void getByIdThrowsNotFoundForForeignOrMissingEvent() {
        when(userService.getCurrentUser()).thenReturn(user);
        when(eventRepository.findByIdAndUserId(99L, 1L)).thenReturn(null);

        NotFoundException exception = assertThrows(NotFoundException.class, () -> eventService.getById(99L));

        assertEquals("Событие не найдено", exception.getMessage());
    }

    @Test
    void updateChangesFieldsAndSaves() {
        LocalDateTime newDateTime = LocalDateTime.of(2027, 1, 10, 12, 0);
        Event event = Event.builder()
                .id(5L)
                .user(user)
                .title("Старое название")
                .description("Старое описание")
                .eventDateTime(LocalDateTime.of(2026, 12, 1, 10, 0))
                .build();
        EventRequest request = EventRequest.builder()
                .title("  Новое название  ")
                .description("Новое описание")
                .eventDateTime(newDateTime)
                .build();
        when(userService.getCurrentUser()).thenReturn(user);
        when(eventRepository.findByIdAndUserId(5L, 1L)).thenReturn(event);
        when(eventRepository.save(any(Event.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Event updated = eventService.update(5L, request);

        assertEquals("Новое название", updated.getTitle());
        assertEquals("Новое описание", updated.getDescription());
        assertEquals(newDateTime, updated.getEventDateTime());
        verify(eventRepository).save(event);
        verifyNoInteractions(reminderRepository);
    }

    @Test
    void deleteRemovesOwnEvent() {
        Event event = Event.builder().id(5L).user(user).title("Встреча").build();
        when(userService.getCurrentUser()).thenReturn(user);
        when(eventRepository.findByIdAndUserId(5L, 1L)).thenReturn(event);

        eventService.delete(5L);

        verify(eventRepository).delete(event);
    }
}
