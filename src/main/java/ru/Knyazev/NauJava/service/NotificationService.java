package ru.Knyazev.NauJava.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.Knyazev.NauJava.dto.mapper.DtoMapper;
import ru.Knyazev.NauJava.dto.response.PendingNotificationResponse;
import ru.Knyazev.NauJava.entity.Reminder;
import ru.Knyazev.NauJava.entity.User;
import ru.Knyazev.NauJava.exception.NotFoundException;
import ru.Knyazev.NauJava.repository.ReminderRepository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NotificationService {
    private final ReminderRepository reminderRepository;
    private final UserService userService;
    private final DtoMapper dtoMapper;
    private final Clock clock;

    public List<PendingNotificationResponse> getPending() {
        User user = userService.getCurrentUser();

        return reminderRepository.findPendingForUser(user.getId(), LocalDateTime.now(clock)).stream()
                .map(dtoMapper::toPendingNotificationResponse)
                .toList();
    }

    @Transactional
    public void acknowledge(Long reminderId) {
        User user = userService.getCurrentUser();
        Reminder reminder = reminderRepository.findByIdAndEventUserId(reminderId, user.getId());

        if (reminder == null) {
            throw new NotFoundException("Напоминание не найдено");
        }

        reminder.setBrowserNotified(true);
        reminderRepository.save(reminder);

        log.info("Напоминание {} подтверждено пользователем {}", reminderId, user.getUsername());
    }
}
