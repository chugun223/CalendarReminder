package ru.Knyazev.NauJava.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EventService {
    private static final LocalDateTime MIN_DATE_TIME = LocalDateTime.of(1900, 1, 1, 0, 0);
    private static final LocalDateTime MAX_DATE_TIME = LocalDateTime.of(2999, 12, 31, 23, 59, 59);

    private final EventRepository eventRepository;
    private final ReminderRepository reminderRepository;
    private final UserService userService;

    @Transactional
    public Event create(EventRequest request) {
        User user = userService.getCurrentUser();

        Event event = Event.builder()
                .user(user)
                .title(request.getTitle().trim())
                .description(request.getDescription())
                .eventDateTime(request.getEventDateTime())
                .build();

        Event saved = eventRepository.save(event);

        reminderRepository.save(Reminder.builder()
                .event(saved)
                .remindAt(saved.getEventDateTime())
                .message(saved.getTitle())
                .build());

        log.info("Создано событие {} и автоматическое напоминание для пользователя {}",
                saved.getId(), user.getUsername());
        return saved;
    }

    public List<Event> getAll(String title, LocalDateTime from, LocalDateTime to) {
        User user = userService.getCurrentUser();

        String normalizedTitle = title == null ? "" : title.trim();
        LocalDateTime normalizedFrom = from == null ? MIN_DATE_TIME : from;
        LocalDateTime normalizedTo = to == null ? MAX_DATE_TIME : to;

        if (normalizedFrom.isAfter(normalizedTo)) {
            throw new ValidationException("Начальная дата не может быть позже конечной");
        }

        return eventRepository.search(user.getId(), normalizedTitle, normalizedFrom, normalizedTo);
    }

    public Event getById(Long id) {
        User user = userService.getCurrentUser();

        Event event = eventRepository.findByIdAndUserId(id, user.getId());

        if (event == null) {
            throw new NotFoundException("Событие не найдено");
        }

        return event;
    }

    @Transactional
    public Event update(Long id, EventRequest request) {
        Event event = getById(id);

        event.setTitle(request.getTitle().trim());
        event.setDescription(request.getDescription());
        event.setEventDateTime(request.getEventDateTime());

        Event saved = eventRepository.save(event);
        log.info("Обновлено событие {}", saved.getId());
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        Event event = getById(id);
        eventRepository.delete(event);
        log.info("Удалено событие {}", id);
    }
}
