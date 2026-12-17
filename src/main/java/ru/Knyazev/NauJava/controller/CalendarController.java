package ru.Knyazev.NauJava.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.Knyazev.NauJava.dto.request.EventRequest;
import ru.Knyazev.NauJava.dto.request.ReminderRequest;
import ru.Knyazev.NauJava.entity.Event;
import ru.Knyazev.NauJava.entity.Reminder;
import ru.Knyazev.NauJava.entity.User;
import ru.Knyazev.NauJava.exception.NotFoundException;
import ru.Knyazev.NauJava.exception.ValidationException;
import ru.Knyazev.NauJava.service.EventService;
import ru.Knyazev.NauJava.service.ReminderService;
import ru.Knyazev.NauJava.service.UserService;

import java.security.Principal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.SortedSet;
import java.util.TreeSet;

@Controller
@RequiredArgsConstructor
public class CalendarController {
    private static final DateTimeFormatter FILTER_DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private final EventService eventService;
    private final ReminderService reminderService;
    private final UserService userService;

    @GetMapping("/calendar")
    public String calendar(@RequestParam(required = false) String title, @RequestParam(required = false) String from, @RequestParam(required = false) String to, @RequestParam(required = false) Long eventId, @RequestParam(required = false) Long editEventId, @RequestParam(required = false) Long editReminderId, Principal principal, Model model) {
        populateCalendar(model, principal, title, from, to, eventId, editEventId, editReminderId);
        return "calendar";
    }

    @PostMapping("/calendar/events")
    public String createEvent(@Valid @ModelAttribute("createEventForm") EventRequest request, BindingResult bindingResult, Principal principal, Model model, RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("createEventError", true);
            populateCalendar(model, principal, null, null, null, null, null, null);
            return "calendar";
        }

        Event event = eventService.create(request);
        redirectAttributes.addFlashAttribute("successMessage", "Событие создано");
        return "redirect:/calendar?eventId=" + event.getId();
    }

    @PostMapping("/calendar/events/{id}")
    public String updateEvent(@PathVariable Long id, @Valid @ModelAttribute("editEventForm") EventRequest request, BindingResult bindingResult, Principal principal, Model model, RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            populateCalendar(model, principal, null, null, null, id, id, null);
            return "calendar";
        }

        try {
            eventService.update(id, request);
            redirectAttributes.addFlashAttribute("successMessage", "Событие обновлено");
            return "redirect:/calendar?eventId=" + id;
        } catch (NotFoundException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
            return "redirect:/calendar";
        }
    }

    @PostMapping("/calendar/events/{id}/delete")
    public String deleteEvent(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            eventService.delete(id);
            redirectAttributes.addFlashAttribute("successMessage", "Событие удалено");
        } catch (NotFoundException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/calendar";
    }

    @PostMapping("/calendar/events/{eventId}/reminders")
    public String createReminder(@PathVariable Long eventId, @Valid @ModelAttribute("createReminderForm") ReminderRequest request, BindingResult bindingResult, Principal principal, Model model, RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("createReminderError", true);
            populateCalendar(model, principal, null, null, null, eventId, null, null);
            return "calendar";
        }

        try {
            reminderService.create(eventId, request);
            redirectAttributes.addFlashAttribute("successMessage", "Напоминание создано");
            return "redirect:/calendar?eventId=" + eventId;
        } catch (NotFoundException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
            return "redirect:/calendar";
        }
    }

    @PostMapping("/calendar/events/{eventId}/reminders/{reminderId}")
    public String updateReminder(@PathVariable Long eventId, @PathVariable Long reminderId, @Valid @ModelAttribute("editReminderForm") ReminderRequest request, BindingResult bindingResult, Principal principal, Model model, RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            populateCalendar(model, principal, null, null, null, eventId, null, reminderId);
            return "calendar";
        }

        try {
            reminderService.update(eventId, reminderId, request);
            redirectAttributes.addFlashAttribute("successMessage", "Напоминание обновлено");
            return "redirect:/calendar?eventId=" + eventId;
        } catch (NotFoundException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
            return "redirect:/calendar?eventId=" + eventId;
        }
    }

    @PostMapping("/calendar/timezone")
    public String updateTimezone(@RequestParam String timezone,
                                 @RequestParam(required = false) Long eventId,
                                 RedirectAttributes redirectAttributes) {
        try {
            userService.updateTimezone(timezone);
            redirectAttributes.addFlashAttribute("successMessage", "Часовой пояс сохранён: " + timezone);
        } catch (ValidationException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return eventId != null ? "redirect:/calendar?eventId=" + eventId : "redirect:/calendar";
    }

    @PostMapping("/calendar/events/{eventId}/reminders/{reminderId}/delete")
    public String deleteReminder(@PathVariable Long eventId, @PathVariable Long reminderId, RedirectAttributes redirectAttributes) {
        try {
            reminderService.delete(eventId, reminderId);
            redirectAttributes.addFlashAttribute("successMessage", "Напоминание удалено");
        } catch (NotFoundException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/calendar?eventId=" + eventId;
    }

    private void populateCalendar(Model model, Principal principal, String title, String from, String to, Long eventId, Long editEventId, Long editReminderId) {
        model.addAttribute("username", principal.getName());

        User currentUser = userService.getCurrentUser();
        SortedSet<String> timezones = new TreeSet<>(ZoneId.getAvailableZoneIds());
        timezones.removeIf(zone -> zone.startsWith("SystemV/"));
        timezones.add(currentUser.getTimezone());
        model.addAttribute("currentTimezone", currentUser.getTimezone());
        model.addAttribute("timezones", timezones);

        model.addAttribute("filterTitle", title == null ? "" : title);
        model.addAttribute("filterFrom", from == null ? "" : from);
        model.addAttribute("filterTo", to == null ? "" : to);

        LocalDateTime fromDateTime = parseFilterDateTime(from);
        LocalDateTime toDateTime = parseFilterDateTime(to);
        if (from != null && !from.isBlank() && fromDateTime == null) {
            putError(model, "Некорректный формат начальной даты");
        }
        if (to != null && !to.isBlank() && toDateTime == null) {
            putError(model, "Некорректный формат конечной даты");
        }

        List<Event> events = List.of();
        try {
            events = eventService.getAll(title, fromDateTime, toDateTime);
        } catch (ValidationException exception) {
            putError(model, exception.getMessage());
        }
        model.addAttribute("events", events);

        Long selectedEventId = eventId != null ? eventId : editEventId;
        Event selectedEvent = null;
        List<Reminder> reminders = List.of();
        if (selectedEventId != null) {
            selectedEvent = findEvent(selectedEventId, model);
            if (selectedEvent != null) {
                reminders = reminderService.getByEvent(selectedEventId);
            }
        }
        model.addAttribute("selectedEventId", selectedEvent != null ? selectedEvent.getId() : null);
        model.addAttribute("selectedEvent", selectedEvent);
        model.addAttribute("reminders", reminders);

        if (!model.containsAttribute("createEventForm")) {
            model.addAttribute("createEventForm", new EventRequest());
        }
        if (!model.containsAttribute("createReminderForm")) {
            model.addAttribute("createReminderForm", new ReminderRequest());
        }

        if (editEventId != null) {
            if (model.containsAttribute("editEventForm")) {
                model.addAttribute("editingEventId", editEventId);
            } else {
                Event editEvent = selectedEvent != null && selectedEvent.getId().equals(editEventId)
                        ? selectedEvent
                        : findEvent(editEventId, model);
                if (editEvent != null) {
                    model.addAttribute("editingEventId", editEvent.getId());
                    model.addAttribute("editEventForm", toEventForm(editEvent));
                }
            }
        }

        if (editReminderId != null && selectedEvent != null) {
            if (model.containsAttribute("editReminderForm")) {
                model.addAttribute("editingReminderId", editReminderId);
            } else {
                Reminder editReminder = reminders.stream()
                        .filter(reminder -> reminder.getId().equals(editReminderId))
                        .findFirst()
                        .orElse(null);
                if (editReminder != null) {
                    model.addAttribute("editingReminderId", editReminder.getId());
                    model.addAttribute("editReminderForm", toReminderForm(editReminder));
                } else {
                    putError(model, "Напоминание не найдено");
                }
            }
        }
    }

    private Event findEvent(Long id, Model model) {
        try {
            return eventService.getById(id);
        } catch (NotFoundException exception) {
            putError(model, exception.getMessage());
            return null;
        }
    }

    private void putError(Model model, String message) {
        if (!model.containsAttribute("errorMessage")) {
            model.addAttribute("errorMessage", message);
        }
    }

    private LocalDateTime parseFilterDateTime(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(value, FILTER_DATE_TIME);
        } catch (DateTimeParseException exception) {
            return null;
        }
    }

    private EventRequest toEventForm(Event event) {
        return EventRequest.builder()
                .title(event.getTitle())
                .description(event.getDescription())
                .eventDateTime(event.getEventDateTime())
                .build();
    }

    private ReminderRequest toReminderForm(Reminder reminder) {
        return ReminderRequest.builder()
                .remindAt(reminder.getRemindAt())
                .message(reminder.getMessage())
                .build();
    }
}
