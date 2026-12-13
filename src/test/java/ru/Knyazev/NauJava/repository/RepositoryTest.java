package ru.Knyazev.NauJava.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import ru.Knyazev.NauJava.entity.Event;
import ru.Knyazev.NauJava.entity.Reminder;
import ru.Knyazev.NauJava.entity.User;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class RepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private ReminderRepository reminderRepository;

    @Test
    void repositoriesCanReadTestData() {
        User user = userRepository.findByUsername("ivanov");
        assertTrue(userRepository.existsByUsername("ivanov"));
        assertTrue(userRepository.existsByEmail("ivanov@example.com"));

        assertEquals(2, eventRepository.findByUserIdOrderByEventDateTimeAsc(user.getId()).size());

        Event event = eventRepository.findByIdAndUserId(1L, user.getId());
        assertEquals("Встреча с командой", event.getTitle());
        assertNull(eventRepository.findByIdAndUserId(1L, 2L));

        assertEquals(2, reminderRepository.findByEventIdOrderByRemindAtAsc(event.getId()).size());

        Reminder reminder = reminderRepository.findByIdAndEventId(1L, event.getId());
        assertEquals("Через 30 минут встреча с командой", reminder.getMessage());
        assertNull(reminderRepository.findByIdAndEventId(1L, 2L));

        LocalDateTime from = LocalDateTime.of(2026, 1, 1, 0, 0);
        LocalDateTime to = LocalDateTime.of(2026, 12, 31, 23, 59);

        assertFalse(eventRepository.search(user.getId(), "встреча", from, to).isEmpty());
        assertEquals(1, eventRepository.search(
                user.getId(),
                "",
                LocalDateTime.of(2026, 12, 16, 0, 0),
                to
        ).size());
        assertEquals(2, eventRepository.search(user.getId(), "", from, to).size());

        LocalDateTime now = LocalDateTime.of(2026, 12, 12, 23, 59);
        assertTrue(reminderRepository.findByRemindAtLessThanEqualAndEmailSentFalse(now).stream()
                .anyMatch(item -> "Просроченное напоминание для проверки планировщика".equals(item.getMessage())));
        assertTrue(reminderRepository.findByRemindAtLessThanEqualAndBrowserNotifiedFalse(now).stream()
                .anyMatch(item -> "Просроченное напоминание для проверки планировщика".equals(item.getMessage())));
    }
}
