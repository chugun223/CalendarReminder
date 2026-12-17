package ru.Knyazev.NauJava.dto.mapper;

import org.springframework.stereotype.Component;
import ru.Knyazev.NauJava.dto.response.EventResponse;
import ru.Knyazev.NauJava.dto.response.PendingNotificationResponse;
import ru.Knyazev.NauJava.dto.response.ReminderResponse;
import ru.Knyazev.NauJava.dto.response.UserResponse;
import ru.Knyazev.NauJava.entity.Event;
import ru.Knyazev.NauJava.entity.Reminder;
import ru.Knyazev.NauJava.entity.User;

@Component
public class DtoMapper {

    public UserResponse toUserResponse(User user) {
        if (user == null) {
            return null;
        }

        return UserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .timezone(user.getTimezone())
                .createdAt(user.getCreatedAt())
                .build();
    }

    public EventResponse toEventResponse(Event event) {
        if (event == null) {
            return null;
        }

        return EventResponse.builder()
                .id(event.getId())
                .title(event.getTitle())
                .description(event.getDescription())
                .eventDateTime(event.getEventDateTime())
                .createdAt(event.getCreatedAt())
                .updatedAt(event.getUpdatedAt())
                .build();
    }

    public ReminderResponse toReminderResponse(Reminder reminder) {
        if (reminder == null) {
            return null;
        }

        return ReminderResponse.builder()
                .id(reminder.getId())
                .eventId(reminder.getEvent() != null ? reminder.getEvent().getId() : null)
                .remindAt(reminder.getRemindAt())
                .message(reminder.getMessage())
                .emailSent(reminder.isEmailSent())
                .browserNotified(reminder.isBrowserNotified())
                .createdAt(reminder.getCreatedAt())
                .build();
    }

    public PendingNotificationResponse toPendingNotificationResponse(Reminder reminder) {
        if (reminder == null) {
            return null;
        }

        Event event = reminder.getEvent();

        return PendingNotificationResponse.builder()
                .reminderId(reminder.getId())
                .eventId(event != null ? event.getId() : null)
                .eventTitle(event != null ? event.getTitle() : null)
                .eventDateTime(event != null ? event.getEventDateTime() : null)
                .message(reminder.getMessage())
                .remindAt(reminder.getRemindAt())
                .build();
    }
}
