package ru.Knyazev.NauJava.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.Knyazev.NauJava.entity.Event;

@Repository
public interface EventRepository extends JpaRepository<Event, Long> {
}
