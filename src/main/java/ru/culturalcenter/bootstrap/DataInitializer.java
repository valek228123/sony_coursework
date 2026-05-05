package ru.culturalcenter.bootstrap;

import org.mindrot.jbcrypt.BCrypt;
import ru.culturalcenter.model.entities.*;
import ru.culturalcenter.repository.RepositoryFactory;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * Ensures required reference data exists (idempotent).
 *
 * Note: This project is not Spring-based, so this is called manually from startup.
 */
public final class DataInitializer {
    private final RepositoryFactory repositories;

    public DataInitializer(RepositoryFactory repositories) {
        this.repositories = Objects.requireNonNull(repositories, "repositories");
    }

    public void init() {
        ensureRole(RoleName.CLIENT, "Client user");
        ensureRole(RoleName.EMPLOYEE, "Employee user");
        ensureRole(RoleName.ADMIN, "Administrator");
        ensureDefaultAdmin();
        ensureVenues();
        ensureEmployees();
        ensureEvents();
    }

    private void ensureRole(RoleName roleName, String description) {
        boolean exists = repositories.roles().findByRoleName(roleName).isPresent();
        if (exists) return;

        Role role = new Role();
        role.setRoleName(roleName);
        role.setDescription(description);
        repositories.roles().save(role);
    }

    private void ensureDefaultAdmin() {
        Role adminRole = repositories.roles()
                .findByRoleName(RoleName.ADMIN)
                .orElseThrow(() -> new RuntimeException("Role ADMIN is missing"));

        User admin = repositories.users().findByLogin("admin").orElse(null);
        if (admin == null) {
            admin = new User();
            admin.setLogin("admin");
            admin.setEmail("admin@local");
            admin.setFullName("System Administrator");
            admin.setPhone(null);
            admin.setCreatedAt(LocalDateTime.now());
        }

        // Ensure admin/admin works with BCrypt-based login.
        String currentHash = admin.getPasswordHash();
        if (currentHash == null || !currentHash.startsWith("$2")) {
            admin.setPasswordHash(BCrypt.hashpw("admin", BCrypt.gensalt()));
        }
        admin.setActive(true);
        admin.setRole(adminRole);
        repositories.users().save(admin);
    }

    private void ensureVenues() {
        List<Venue> existing = repositories.venues().findAll();
        if (!existing.isEmpty()) return;

        saveVenue("Большой зал",
                "ул. Культурная, 1",
                300,
                "Главный концертный зал с профессиональной акустикой и современным световым оборудованием");

        saveVenue("Малая сцена",
                "ул. Культурная, 1",
                80,
                "Камерная площадка для спектаклей, лекций и творческих встреч");

        saveVenue("Арт-галерея",
                "ул. Культурная, 3",
                60,
                "Выставочный зал для живописи, графики и скульптуры");

        saveVenue("Конференц-зал",
                "пр. Центральный, 12",
                120,
                "Современный зал для конференций, семинаров и мастер-классов с проекционным оборудованием");
    }

    private Venue saveVenue(String name, String address, int capacity, String description) {
        Venue v = new Venue();
        v.setName(name);
        v.setAddress(address);
        v.setCapacity(capacity);
        v.setDescription(description);
        return repositories.venues().save(v);
    }

    private void ensureEmployees() {
        List<Employee> existing = repositories.employees().findAll();
        if (!existing.isEmpty()) return;

        saveEmployee("Иванова Мария Сергеевна", "Художественный руководитель", "+7 (900) 111-22-33", "ivanova@culturalcenter.ru");
        saveEmployee("Петров Алексей Николаевич", "Режиссёр", "+7 (900) 444-55-66", "petrov@culturalcenter.ru");
        saveEmployee("Сидорова Елена Викторовна", "Куратор выставок", "+7 (900) 777-88-99", "sidorova@culturalcenter.ru");
    }

    private Employee saveEmployee(String fullName, String position, String phone, String email) {
        Employee e = new Employee();
        e.setFullName(fullName);
        e.setPosition(position);
        e.setPhone(phone);
        e.setEmail(email);
        return repositories.employees().save(e);
    }

    private void ensureEvents() {
        List<Event> existing = repositories.events().findAll();
        if (!existing.isEmpty()) return;

        List<Venue> venues = repositories.venues().findAll();
        List<Employee> employees = repositories.employees().findAll();
        if (venues.isEmpty() || employees.isEmpty()) return;

        Venue mainHall   = venues.get(0);
        Venue smallStage = venues.get(1);
        Venue gallery    = venues.get(2);
        Venue confRoom   = venues.get(3);

        Employee director = employees.get(0);
        Employee director2 = employees.get(1);
        Employee curator  = employees.get(2);

        LocalDateTime base = LocalDateTime.now().plusDays(7).withHour(18).withMinute(0).withSecond(0).withNano(0);

        saveEvent("Симфонический вечер", "Концерт",
                "Вечер классической музыки в исполнении городского симфонического оркестра. Прозвучат произведения Чайковского, Рахманинова и Шостаковича.",
                base, 120, 250, new BigDecimal("500.00"), mainHall, director);

        saveEvent("Спектакль «Вишнёвый сад»", "Театр",
                "Классическая постановка пьесы А.П. Чехова в современной интерпретации. Режиссёр — Алексей Петров.",
                base.plusDays(3).withHour(19), 100, 75, new BigDecimal("350.00"), smallStage, director2);

        saveEvent("Выставка современного искусства", "Выставка",
                "Экспозиция работ молодых художников региона. Живопись, графика, инсталляции.",
                base.plusDays(1).withHour(10), 180, 60, new BigDecimal("150.00"), gallery, curator);

        saveEvent("Мастер-класс по акварели", "Мастер-класс",
                "Практический мастер-класс для начинающих. Все материалы включены в стоимость.",
                base.plusDays(5).withHour(14), 90, 20, new BigDecimal("800.00"), confRoom, curator);

        saveEvent("Джазовый квартет", "Концерт",
                "Вечер живого джаза: стандарты и авторские композиции в исполнении квартета «Импровизация».",
                base.plusDays(10).withHour(20), 90, 75, new BigDecimal("400.00"), smallStage, director);

        saveEvent("Открытая лекция: История кино", "Лекция",
                "Обзорная лекция об истории мирового кинематографа с показом фрагментов культовых фильмов.",
                base.plusDays(7).withHour(17), 60, 100, new BigDecimal("0.00"), confRoom, director2);
    }

    private void saveEvent(String title, String type, String description,
                           LocalDateTime start, int durationMinutes, int maxCapacity,
                           BigDecimal price, Venue venue, Employee employee) {
        Event e = new Event();
        e.setTitle(title);
        e.setType(type);
        e.setDescription(description);
        e.setStartDateTime(start);
        e.setDurationMinutes(durationMinutes);
        e.setMaxCapacity(maxCapacity);
        e.setCurrentBookings(0);
        e.setPrice(price);
        e.setStatus(EventStatus.ACTIVE);
        e.setVenue(venue);
        e.setEmployee(employee);
        repositories.events().save(e);
    }
}

