package ru.Knyazev.NauJava.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import ru.Knyazev.NauJava.entity.Event;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface EventRepository extends JpaRepository<Event, Long> {
    List<Event> findByUserIdOrderByEventDateTimeAsc(Long userId);

    Event findByIdAndUserId(Long id, Long userId);

    @Query("""
            SELECT e FROM Event e
            WHERE e.user.id = :userId
              AND LOWER(e.title) LIKE LOWER(CONCAT('%', :title, '%'))
              AND e.eventDateTime >= :from
              AND e.eventDateTime <= :to
            ORDER BY e.eventDateTime ASC
            """)
    List<Event> search(@Param("userId") Long userId, @Param("title") String title, @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
