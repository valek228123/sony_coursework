package ru.culturalcenter.repository;

import ru.culturalcenter.repository.impl.*;

/**
 * Singleton-фабрика репозиториев на Hibernate (EntityManager).
 */
public final class HibernateRepositoryFactory implements RepositoryFactory {
    private static volatile HibernateRepositoryFactory instance;

    private final HibernateUtil hibernate;

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final VenueRepository venueRepository;
    private final EmployeeRepository employeeRepository;
    private final EventRepository eventRepository;
    private final BookingRepository bookingRepository;
    private final ReviewRepository reviewRepository;
    private final ServiceCategoryRepository serviceCategoryRepository;
    private final ServiceRepository serviceRepository;
    private final NotificationRepository notificationRepository;

    private HibernateRepositoryFactory(HibernateUtil hibernate) {
        this.hibernate = hibernate;

        this.roleRepository = new JpaRoleRepository(hibernate);
        this.userRepository = new JpaUserRepository(hibernate);
        this.venueRepository = new JpaVenueRepository(hibernate);
        this.employeeRepository = new JpaEmployeeRepository(hibernate);
        this.eventRepository = new JpaEventRepository(hibernate);
        this.bookingRepository = new JpaBookingRepository(hibernate);
        this.reviewRepository = new JpaReviewRepository(hibernate);
        this.serviceCategoryRepository = new JpaServiceCategoryRepository(hibernate);
        this.serviceRepository = new JpaServiceRepository(hibernate);
        this.notificationRepository = new JpaNotificationRepository(hibernate);
    }

    public static HibernateRepositoryFactory getInstance() {
        HibernateRepositoryFactory local = instance;
        if (local == null) {
            synchronized (HibernateRepositoryFactory.class) {
                local = instance;
                if (local == null) {
                    local = new HibernateRepositoryFactory(HibernateUtil.getInstance());
                    instance = local;
                }
            }
        }
        return local;
    }

    public HibernateUtil hibernate() {
        return hibernate;
    }

    @Override
    public RoleRepository roles() {
        return roleRepository;
    }

    @Override
    public UserRepository users() {
        return userRepository;
    }

    @Override
    public VenueRepository venues() {
        return venueRepository;
    }

    @Override
    public EmployeeRepository employees() {
        return employeeRepository;
    }

    @Override
    public EventRepository events() {
        return eventRepository;
    }

    @Override
    public BookingRepository bookings() {
        return bookingRepository;
    }

    @Override
    public ReviewRepository reviews() {
        return reviewRepository;
    }

    @Override
    public ServiceCategoryRepository serviceCategories() {
        return serviceCategoryRepository;
    }

    @Override
    public ServiceRepository services() {
        return serviceRepository;
    }

    @Override
    public NotificationRepository notifications() {
        return notificationRepository;
    }
}

