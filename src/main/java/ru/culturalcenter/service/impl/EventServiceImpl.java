package ru.culturalcenter.service.impl;

import ru.culturalcenter.model.entities.Employee;
import ru.culturalcenter.model.entities.Event;
import ru.culturalcenter.model.entities.EventStatus;
import ru.culturalcenter.model.entities.Venue;
import ru.culturalcenter.repository.RepositoryFactory;
import ru.culturalcenter.service.EventService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

public final class EventServiceImpl implements EventService {
    private final RepositoryFactory repositories;

    public EventServiceImpl(RepositoryFactory repositories) {
        this.repositories = Objects.requireNonNull(repositories, "repositories");
    }

    @Override
    public List<Event> getAvailableEvents() {
        return repositories.events().findAvailableEvents();
    }

    @Override
    public Event getEventById(Long eventId) {
        if (eventId == null) throw new RuntimeException("ID мероприятия обязателен");
        return repositories.events()
                .findById(eventId)
                .orElseThrow(() -> new RuntimeException("Мероприятие не найдено"));
    }

    @Override
    public Event createEvent(String title, String type, String description, LocalDateTime startDateTime, int durationMinutes,
                             int maxCapacity, BigDecimal price, EventStatus status, Long venueId, Long employeeId) {
        if (title == null || title.isBlank()) throw new RuntimeException("Название обязательно");
        if (type == null || type.isBlank()) throw new RuntimeException("Тип обязателен");
        if (startDateTime == null) throw new RuntimeException("Дата начала обязательна");
        if (startDateTime.isBefore(LocalDateTime.now())) throw new RuntimeException("Дата начала должна быть в будущем");
        if (durationMinutes <= 0) throw new RuntimeException("Продолжительность должна быть больше 0");
        if (maxCapacity <= 0) throw new RuntimeException("Вместимость должна быть больше 0");
        if (price == null) throw new RuntimeException("Цена обязательна");
        if (price.compareTo(java.math.BigDecimal.ZERO) < 0) throw new RuntimeException("Цена не может быть отрицательной");
        if (status == null) throw new RuntimeException("Статус обязателен");

        Venue venue = repositories.venues().findById(venueId)
                .orElseThrow(() -> new RuntimeException("Площадка не найдена"));
        Employee employee = repositories.employees().findById(employeeId)
                .orElseThrow(() -> new RuntimeException("Сотрудник не найден"));

        Event e = new Event();
        e.setTitle(title);
        e.setType(type);
        e.setDescription(description);
        e.setStartDateTime(startDateTime);
        e.setDurationMinutes(durationMinutes);
        e.setMaxCapacity(maxCapacity);
        e.setCurrentBookings(0);
        e.setPrice(price);
        e.setStatus(status);
        e.setVenue(venue);
        e.setEmployee(employee);
        return repositories.events().save(e);
    }

    @Override
    public Event updateEvent(Long eventId, String title, String type, String description, LocalDateTime startDateTime,
                             Integer durationMinutes, Integer maxCapacity, BigDecimal price, EventStatus status,
                             Long venueId, Long employeeId) {
        Event e = getEventById(eventId);
        if (title != null && !title.isBlank()) e.setTitle(title);
        if (type != null && !type.isBlank()) e.setType(type);
        if (description != null) e.setDescription(description);
        if (startDateTime != null) {
            if (startDateTime.isBefore(LocalDateTime.now())) throw new RuntimeException("Дата начала должна быть в будущем");
            e.setStartDateTime(startDateTime);
        }
        if (durationMinutes != null) {
            if (durationMinutes <= 0) throw new RuntimeException("Продолжительность должна быть больше 0");
            e.setDurationMinutes(durationMinutes);
        }
        if (maxCapacity != null) {
            if (maxCapacity <= 0) throw new RuntimeException("Вместимость должна быть больше 0");
            e.setMaxCapacity(maxCapacity);
        }
        if (price != null) {
            if (price.compareTo(java.math.BigDecimal.ZERO) < 0) throw new RuntimeException("Цена не может быть отрицательной");
            e.setPrice(price);
        }
        if (status != null) e.setStatus(status);
        if (venueId != null) {
            Venue venue = repositories.venues().findById(venueId)
                    .orElseThrow(() -> new RuntimeException("Площадка не найдена"));
            e.setVenue(venue);
        }
        if (employeeId != null) {
            Employee employee = repositories.employees().findById(employeeId)
                    .orElseThrow(() -> new RuntimeException("Сотрудник не найден"));
            e.setEmployee(employee);
        }
        return repositories.events().save(e);
    }

    @Override
    public void deleteEvent(Long eventId) {
        Event e = getEventById(eventId);
        repositories.events().delete(e);
    }

    @Override
    public List<Event> getAllEvents() {
        return repositories.events().findAllWithDetails();
    }

    @Override
    public List<Event> getScheduleForEmployee(Long employeeId) {
        return repositories.events().findAll().stream()
                .filter(e -> e.getEmployee() != null && Objects.equals(e.getEmployee().getEmployeeId(), employeeId))
                .toList();
    }

    @Override
    public List<Event> getEventsForLinkedUser(Long userId) {
        return repositories.events().findByLinkedUserId(userId);
    }
}

