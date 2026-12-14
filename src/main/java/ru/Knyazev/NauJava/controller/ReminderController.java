package ru.Knyazev.NauJava.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.Knyazev.NauJava.dto.mapper.DtoMapper;
import ru.Knyazev.NauJava.dto.request.ReminderRequest;
import ru.Knyazev.NauJava.dto.response.ReminderResponse;
import ru.Knyazev.NauJava.service.ReminderService;

import java.util.List;

@RestController
@RequestMapping("/api/events/{eventId}/reminders")
@RequiredArgsConstructor
public class ReminderController {
    private final ReminderService reminderService;
    private final DtoMapper dtoMapper;

    @GetMapping
    public List<ReminderResponse> getAll(@PathVariable("eventId") @Min(1) Long eventId) {
        return reminderService.getByEvent(eventId).stream()
                .map(dtoMapper::toReminderResponse)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReminderResponse create(@PathVariable("eventId") @Min(1) Long eventId, @RequestBody @Valid ReminderRequest request) {
        return dtoMapper.toReminderResponse(reminderService.create(eventId, request));
    }

    @PutMapping("/{reminderId}")
    public ReminderResponse update(@PathVariable("eventId") @Min(1) Long eventId, @PathVariable("reminderId") @Min(1) Long reminderId, @RequestBody @Valid ReminderRequest request) {
        return dtoMapper.toReminderResponse(reminderService.update(eventId, reminderId, request));
    }

    @DeleteMapping("/{reminderId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("eventId") @Min(1) Long eventId, @PathVariable("reminderId") @Min(1) Long reminderId) {
        reminderService.delete(eventId, reminderId);
    }
}
