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
public class EventResponse {

    private Long id;

    private String title;

    private String description;

    private LocalDateTime eventDateTime;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
