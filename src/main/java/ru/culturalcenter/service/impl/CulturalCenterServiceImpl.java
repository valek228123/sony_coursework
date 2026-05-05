package ru.culturalcenter.service.impl;

import ru.culturalcenter.repository.RepositoryFactory;
import ru.culturalcenter.service.AuthService;
import ru.culturalcenter.service.BookingService;
import ru.culturalcenter.service.CulturalCenterService;
import ru.culturalcenter.service.EmployeeService;
import ru.culturalcenter.service.EventService;
import ru.culturalcenter.service.ReportService;
import ru.culturalcenter.service.ReviewService;
import ru.culturalcenter.service.UserService;
import ru.culturalcenter.service.VenueService;

import java.util.Objects;

/**
 * Пустая реализация сервиса. Реальную бизнес-логику добавите позже.
 */
public final class CulturalCenterServiceImpl implements CulturalCenterService {
    private final RepositoryFactory repositories;

    private final AuthService authService;
    private final UserService userService;
    private final EventService eventService;
    private final BookingService bookingService;
    private final VenueService venueService;
    private final EmployeeService employeeService;
    private final ReviewService reviewService;
    private final ReportService reportService;

    public CulturalCenterServiceImpl(RepositoryFactory repositories) {
        this.repositories = Objects.requireNonNull(repositories, "repositories");
        this.authService = new AuthServiceImpl(this.repositories);
        this.userService = new UserServiceImpl(this.repositories);
        this.eventService = new EventServiceImpl(this.repositories);
        this.bookingService = new BookingServiceImpl(this.repositories);
        this.venueService = new VenueServiceImpl(this.repositories);
        this.employeeService = new EmployeeServiceImpl(this.repositories);
        this.reviewService = new ReviewServiceImpl(this.repositories);
        this.reportService = new ReportServiceImpl(this.repositories);
    }

    @Override
    public AuthService auth() {
        return authService;
    }

    @Override
    public UserService users() {
        return userService;
    }

    @Override
    public EventService events() {
        return eventService;
    }

    @Override
    public BookingService bookings() {
        return bookingService;
    }

    @Override
    public VenueService venues() {
        return venueService;
    }

    @Override
    public EmployeeService employees() {
        return employeeService;
    }

    @Override
    public ReviewService reviews() {
        return reviewService;
    }

    @Override
    public ReportService reports() {
        return reportService;
    }
}

