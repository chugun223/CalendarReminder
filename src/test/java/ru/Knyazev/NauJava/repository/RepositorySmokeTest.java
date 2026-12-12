package ru.Knyazev.NauJava.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import ru.Knyazev.NauJava.entity.Event;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class RepositorySmokeTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private ReminderRepository reminderRepository;

    @Test
    void repositoriesCanReadTestData() {
        assertTrue(userRepository.findAll().stream()
                .anyMatch(user -> "ivanov".equals(user.getUsername())));

        Event event = eventRepository.findAll().stream()
                .filter(item -> "Встреча с командой".equals(item.getTitle()))
                .findFirst()
                .orElseThrow();

        assertEquals("ivanov", event.getUser().getUsername());
        assertEquals(2, event.getReminders().size());

        assertTrue(reminderRepository.findAll().stream()
                .anyMatch(reminder -> reminder.getRemindAt().isBefore(LocalDateTime.now())));
    }
}
