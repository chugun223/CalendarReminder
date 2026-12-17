package ru.Knyazev.NauJava.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import ru.Knyazev.NauJava.entity.Reminder;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ReminderRepository extends JpaRepository<Reminder, Long> {
    List<Reminder> findByEventIdOrderByRemindAtAsc(Long eventId);

    Reminder findByIdAndEventId(Long id, Long eventId);

    Reminder findByIdAndEventUserId(Long id, Long userId);

    @Query("""
            SELECT r FROM Reminder r
            JOIN FETCH r.event e
            JOIN FETCH e.user
            WHERE r.emailSent = false
            ORDER BY r.remindAt ASC
            """)
    List<Reminder> findUnsentWithEventAndUser();

    @Query("""
            SELECT r FROM Reminder r
            JOIN FETCH r.event e
            WHERE e.user.id = :userId
              AND r.remindAt <= :now
              AND r.browserNotified = false
            ORDER BY r.remindAt ASC
            """)
    List<Reminder> findPendingForUser(@Param("userId") Long userId, @Param("now") LocalDateTime now);
}
