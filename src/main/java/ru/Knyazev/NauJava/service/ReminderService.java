package ru.Knyazev.NauJava.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.Knyazev.NauJava.dto.request.ReminderRequest;
import ru.Knyazev.NauJava.entity.Event;
import ru.Knyazev.NauJava.entity.Reminder;
import ru.Knyazev.NauJava.exception.NotFoundException;
import ru.Knyazev.NauJava.repository.ReminderRepository;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReminderService {
    private final ReminderRepository reminderRepository;
    private final EventService eventService;

    public List<Reminder> getByEvent(Long eventId) {
        Event event = eventService.getById(eventId);
        return reminderRepository.findByEventIdOrderByRemindAtAsc(event.getId());
    }

    @Transactional
    public Reminder create(Long eventId, ReminderRequest request) {
        Event event = eventService.getById(eventId);

        Reminder reminder = Reminder.builder()
                .event(event)
                .remindAt(request.getRemindAt())
                .message(request.getMessage().trim())
                .build();

        Reminder saved = reminderRepository.save(reminder);
        log.info("Создано напоминание {} для события {}", saved.getId(), eventId);
        return saved;
    }

    @Transactional
    public Reminder update(Long eventId, Long reminderId, ReminderRequest request) {
        Event event = eventService.getById(eventId);
        Reminder reminder = getReminder(event, reminderId);

        reminder.setRemindAt(request.getRemindAt());
        reminder.setMessage(request.getMessage().trim());
        reminder.setEmailSent(false);
        reminder.setBrowserNotified(false);

        Reminder saved = reminderRepository.save(reminder);
        log.info("Обновлено напоминание {}", reminderId);
        return saved;
    }

    @Transactional
    public void delete(Long eventId, Long reminderId) {
        Event event = eventService.getById(eventId);
        Reminder reminder = getReminder(event, reminderId);

        reminderRepository.delete(reminder);
        log.info("Удалено напоминание {}", reminderId);
    }

    private Reminder getReminder(Event event, Long reminderId) {
        Reminder reminder = reminderRepository.findByIdAndEventId(reminderId, event.getId());

        if (reminder == null) {
            throw new NotFoundException("Напоминание не найдено");
        }

        return reminder;
    }
}
