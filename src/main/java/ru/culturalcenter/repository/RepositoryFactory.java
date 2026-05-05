package ru.culturalcenter.repository;

/**
 * Слой repository: доступ к данным (БД/файлы/внешние сервисы).
 */
public interface RepositoryFactory {
    RoleRepository roles();

    UserRepository users();

    VenueRepository venues();

    EmployeeRepository employees();

    EventRepository events();

    BookingRepository bookings();

    ReviewRepository reviews();

    ServiceCategoryRepository serviceCategories();

    ServiceRepository services();

    NotificationRepository notifications();
}

