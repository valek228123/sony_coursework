package ru.culturalcenter.repository;

/**
 * Заглушка фабрики репозиториев (без реальной БД).
 */
public final class StubRepositoryFactory implements RepositoryFactory {
    private static UnsupportedOperationException notSupported() {
        return new UnsupportedOperationException("StubRepositoryFactory does not provide repositories");
    }

    @Override
    public RoleRepository roles() {
        throw notSupported();
    }

    @Override
    public UserRepository users() {
        throw notSupported();
    }

    @Override
    public VenueRepository venues() {
        throw notSupported();
    }

    @Override
    public EmployeeRepository employees() {
        throw notSupported();
    }

    @Override
    public EventRepository events() {
        throw notSupported();
    }

    @Override
    public BookingRepository bookings() {
        throw notSupported();
    }

    @Override
    public ReviewRepository reviews() {
        throw notSupported();
    }

    @Override
    public ServiceCategoryRepository serviceCategories() {
        throw notSupported();
    }

    @Override
    public ServiceRepository services() {
        throw notSupported();
    }

    @Override
    public NotificationRepository notifications() {
        throw notSupported();
    }
}

