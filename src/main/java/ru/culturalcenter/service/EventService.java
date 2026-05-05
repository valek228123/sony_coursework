package ru.culturalcenter.service;

import ru.culturalcenter.model.entities.Event;
import ru.culturalcenter.model.entities.EventStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface EventService {
    List<Event> getAvailableEvents();

    Event getEventById(Long eventId);

    Event createEvent(String title, String type, String description, LocalDateTime startDateTime,
                      int durationMinutes, int maxCapacity, BigDecimal price, EventStatus status,
                      Long venueId, Long employeeId);

    Event updateEvent(Long eventId, String title, String type, String description, LocalDateTime startDateTime,
                      Integer durationMinutes, Integer maxCapacity, BigDecimal price, EventStatus status,
                      Long venueId, Long employeeId);

    void deleteEvent(Long eventId);

    List<Event> getAllEvents();

    List<Event> getScheduleForEmployee(Long employeeId);

    List<Event> getEventsForLinkedUser(Long userId);
}

