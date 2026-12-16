package ru.Knyazev.NauJava.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EventRequest {

    @NotBlank(message = "Название события не может быть пустым")
    @Size(max = 200, message = "Название события не должно превышать 200 символов")
    private String title;

    @Size(max = 2000, message = "Описание события не должно превышать 2000 символов")
    private String description;

    @NotNull(message = "Укажите дату и время события")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime eventDateTime;
}
