package ru.Knyazev.NauJava.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.Knyazev.NauJava.dto.mapper.DtoMapper;
import ru.Knyazev.NauJava.dto.request.EventRequest;
import ru.Knyazev.NauJava.dto.response.EventResponse;
import ru.Knyazev.NauJava.entity.Event;
import ru.Knyazev.NauJava.service.EventService;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class EventController {

    private final EventService eventService;
    private final DtoMapper dtoMapper;

    @GetMapping
    public List<EventResponse> getAll(@RequestParam(required = false) String title, @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from, @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {
        return eventService.getAll(title, from, to).stream()
                .map(dtoMapper::toEventResponse)
                .toList();
    }

    @GetMapping("/{id}")
    public EventResponse getById(@PathVariable @Min(1) Long id) {
        return dtoMapper.toEventResponse(eventService.getById(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EventResponse create(@RequestBody @Valid EventRequest request) {
        Event event = eventService.create(request);
        return dtoMapper.toEventResponse(event);
    }

    @PutMapping("/{id}")
    public EventResponse update(@PathVariable @Min(1) Long id, @RequestBody @Valid EventRequest request) {
        Event event = eventService.update(id, request);
        return dtoMapper.toEventResponse(event);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable @Min(1) Long id) {
        eventService.delete(id);
    }
}
