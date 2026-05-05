package ru.culturalcenter.service.impl;

import ru.culturalcenter.model.entities.Booking;
import ru.culturalcenter.model.entities.BookingStatus;
import ru.culturalcenter.model.entities.Event;
import ru.culturalcenter.model.entities.EventStatus;
import ru.culturalcenter.model.entities.User;
import ru.culturalcenter.repository.RepositoryFactory;
import ru.culturalcenter.service.BookingService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

public final class BookingServiceImpl implements BookingService {
    private final RepositoryFactory repositories;

    /**
     * Per-event locks to make createBooking thread-safe.
     */
    private final Map<Long, ReentrantLock> locks = new ConcurrentHashMap<>();

    public BookingServiceImpl(RepositoryFactory repositories) {
        this.repositories = Objects.requireNonNull(repositories, "repositories");
    }

    @Override
    public Booking createBooking(Long userId, Long eventId, int seatsCount) {
        if (userId == null) {
            throw new RuntimeException("ID пользователя обязателен");
        }
        if (eventId == null) {
            throw new RuntimeException("ID мероприятия обязателен");
        }
        if (seatsCount <= 0) {
            throw new RuntimeException("Количество мест должно быть больше 0");
        }

        ReentrantLock lock = locks.computeIfAbsent(eventId, id -> new ReentrantLock());
        lock.lock();
        try {
            var eventRepository = repositories.events();

            // 1. Проверка пользователя
            User user = repositories.users()
                    .findById(userId)
                    .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

            // 2. Проверка события
            Event event = eventRepository
                    .findById(eventId)
                    .orElseThrow(() -> new RuntimeException("Мероприятие не найдено"));

            // 3. Проверка статуса события
            if (event.getStatus() == null || event.getStatus() != EventStatus.ACTIVE) {
                throw new RuntimeException("Мероприятие недоступно для бронирования");
            }

            // 4. Проверка доступных мест
            int available = event.getMaxCapacity() - event.getCurrentBookings();
            if (available < seatsCount) {
                // 5. Если мест нет → ошибка
                throw new RuntimeException("Недостаточно мест: доступно " + available + ", запрошено " + seatsCount);
            }

            // 6. Расчёт стоимости
            BigDecimal price = event.getPrice();
            if (price == null) {
                throw new RuntimeException("Цена мероприятия не установлена");
            }
            BigDecimal totalPrice = price.multiply(BigDecimal.valueOf(seatsCount));

            // 7. Создание Booking
            Booking booking = new Booking();
            booking.setUser(user);
            booking.setEvent(event);
            booking.setSeatsCount(seatsCount);
            booking.setCreatedAt(LocalDateTime.now());
            booking.setStatus(BookingStatus.CREATED);
            booking.setTotalPrice(totalPrice);

            Booking saved = repositories.bookings().save(booking);

            // 8. Обновить event.currentBookings
            event.setCurrentBookings(event.getCurrentBookings() + seatsCount);

            // 9. Сохранить event
            eventRepository.save(event);

            return saved;
        } finally {
            lock.unlock();
        }
    }

    @Override
    public Booking getBookingById(Long bookingId) {
        if (bookingId == null) throw new RuntimeException("ID бронирования обязателен");
        return repositories.bookings()
                .findByIdWithDetails(bookingId)
                .orElseThrow(() -> new RuntimeException("Бронирование не найдено"));
    }

    @Override
    public List<Booking> getBookingsByUser(Long userId) {
        if (userId == null) throw new RuntimeException("ID пользователя обязателен");
        return repositories.bookings().findByUserId(userId);
    }

    @Override
    public List<Booking> getAllBookings() {
        return repositories.bookings().findAllWithDetails();
    }

    @Override
    public Booking confirmBooking(Long bookingId) {
        Booking booking = getBookingById(bookingId);
        requireStatus(booking, bookingId, BookingStatus.CREATED);
        booking.setStatus(BookingStatus.CONFIRMED);
        return repositories.bookings().save(booking);
    }

    @Override
    public Booking rejectBooking(Long bookingId) {
        Booking booking = getBookingById(bookingId);
        requireStatus(booking, bookingId, BookingStatus.CREATED);
        booking.setStatus(BookingStatus.REJECTED);
        return repositories.bookings().save(booking);
    }

    @Override
    public Booking cancelBooking(Long bookingId) {
        Booking booking = getBookingById(bookingId);
        BookingStatus current = booking.getStatus();
        if (current == BookingStatus.ATTENDED || current == BookingStatus.CANCELLED || current == BookingStatus.REJECTED) {
            throw new RuntimeException("Невозможно отменить бронирование со статусом " + statusName(current));
        }
        booking.setStatus(BookingStatus.CANCELLED);
        Booking saved = repositories.bookings().save(booking);

        Event event = booking.getEvent();
        if (event != null && (current == BookingStatus.CREATED || current == BookingStatus.CONFIRMED)) {
            event.setCurrentBookings(Math.max(0, event.getCurrentBookings() - booking.getSeatsCount()));
            repositories.events().save(event);
        }

        return saved;
    }

    @Override
    public Booking manageBookingStatus(Long bookingId, BookingStatus status) {
        if (status == null) throw new RuntimeException("Статус обязателен");
        Booking booking = getBookingById(bookingId);
        validateTransition(booking, status);
        booking.setStatus(status);
        return repositories.bookings().save(booking);
    }

    @Override
    public Booking markAttendance(Long bookingId) {
        Booking booking = getBookingById(bookingId);
        requireStatus(booking, bookingId, BookingStatus.CONFIRMED);
        booking.setStatus(BookingStatus.ATTENDED);
        return repositories.bookings().save(booking);
    }

    @Override
    public List<Booking> getBookingsByEvent(Long eventId) {
        if (eventId == null) throw new RuntimeException("ID мероприятия обязателен");
        return repositories.bookings().findByEventId(eventId);
    }

    @Override
    public Booking rescheduleBooking(Long bookingId, Long newEventId) {
        if (newEventId == null) throw new RuntimeException("ID нового мероприятия обязателен");
        Booking booking = getBookingById(bookingId);

        Event oldEvent = booking.getEvent();
        Event newEvent = repositories.events().findById(newEventId)
                .orElseThrow(() -> new RuntimeException("Новое мероприятие не найдено"));

        if (newEvent.getStatus() != EventStatus.ACTIVE) {
            throw new RuntimeException("Новое мероприятие не является активным");
        }

        int available = newEvent.getMaxCapacity() - newEvent.getCurrentBookings();
        if (available < booking.getSeatsCount()) {
            throw new RuntimeException("Недостаточно мест: доступно " + available + ", нужно " + booking.getSeatsCount());
        }

        if (oldEvent != null) {
            oldEvent.setCurrentBookings(oldEvent.getCurrentBookings() - booking.getSeatsCount());
            repositories.events().save(oldEvent);
        }

        newEvent.setCurrentBookings(newEvent.getCurrentBookings() + booking.getSeatsCount());
        repositories.events().save(newEvent);

        booking.setEvent(newEvent);
        return repositories.bookings().save(booking);
    }

    private void requireStatus(Booking booking, Long bookingId, BookingStatus expected) {
        if (booking.getStatus() != expected) {
            throw new RuntimeException("Бронирование #" + bookingId + " должно быть в статусе "
                    + statusName(expected) + ", а не " + statusName(booking.getStatus()));
        }
    }

    private void validateTransition(Booking booking, BookingStatus newStatus) {
        BookingStatus current = booking.getStatus();
        boolean allowed = switch (newStatus) {
            case CONFIRMED -> current == BookingStatus.CREATED;
            case REJECTED  -> current == BookingStatus.CREATED;
            case PAID      -> current == BookingStatus.CONFIRMED;
            case ATTENDED  -> current == BookingStatus.CONFIRMED || current == BookingStatus.PAID;
            case CANCELLED -> current != BookingStatus.ATTENDED && current != BookingStatus.CANCELLED && current != BookingStatus.REJECTED;
            case CREATED   -> false;
        };
        if (!allowed) {
            throw new RuntimeException("Невозможно изменить статус с "
                    + statusName(current) + " на " + statusName(newStatus));
        }
    }

    private static String statusName(BookingStatus s) {
        if (s == null) return "—";
        return switch (s) {
            case CREATED   -> "Ожидает подтверждения";
            case CONFIRMED -> "Подтверждено";
            case CANCELLED -> "Отменено";
            case REJECTED  -> "Отклонено";
            case ATTENDED  -> "Посещено";
            case PAID      -> "Оплачено";
        };
    }
}

