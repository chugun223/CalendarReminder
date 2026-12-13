package ru.Knyazev.NauJava.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.Knyazev.NauJava.entity.Reminder;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ReminderRepository extends JpaRepository<Reminder, Long> {
    List<Reminder> findByEventIdOrderByRemindAtAsc(Long eventId);

    Reminder findByIdAndEventId(Long id, Long eventId);

    List<Reminder> findByRemindAtLessThanEqualAndEmailSentFalse(LocalDateTime now);

    List<Reminder> findByRemindAtLessThanEqualAndBrowserNotifiedFalse(LocalDateTime now);
}
