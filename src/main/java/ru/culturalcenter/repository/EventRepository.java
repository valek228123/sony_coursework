package ru.culturalcenter.repository;

import ru.culturalcenter.model.entities.Event;

import java.time.LocalDateTime;
import java.util.List;

public interface EventRepository extends GenericRepository<Event, Long> {
    List<Event> findAvailableEvents();
    List<Event> findAllWithDetails();
    List<Event> findByLinkedUserId(Long userId);
    List<Event> findByStartInPeriod(LocalDateTime from, LocalDateTime to);
}

