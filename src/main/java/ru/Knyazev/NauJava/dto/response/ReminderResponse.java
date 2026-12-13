package ru.Knyazev.NauJava.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReminderResponse {

    private Long id;

    private Long eventId;

    private LocalDateTime remindAt;

    private String message;

    private boolean emailSent;

    private boolean browserNotified;

    private LocalDateTime createdAt;
}
