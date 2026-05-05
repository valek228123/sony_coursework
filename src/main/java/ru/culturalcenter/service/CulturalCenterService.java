package ru.culturalcenter.service;

/**
 * Слой service: бизнес-логика приложения.
 * Каркас: методы добавите под ваши use-case'ы (мероприятия, бронирования, сотрудники, билеты и т.д.).
 */
public interface CulturalCenterService {
    AuthService auth();

    UserService users();

    EventService events();

    BookingService bookings();

    VenueService venues();

    EmployeeService employees();

    ReviewService reviews();

    ReportService reports();
}

