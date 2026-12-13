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
public class PendingNotificationResponse {

    private Long reminderId;

    private Long eventId;

    private String eventTitle;

    private LocalDateTime eventDateTime;

    private String message;

    private LocalDateTime remindAt;
}
