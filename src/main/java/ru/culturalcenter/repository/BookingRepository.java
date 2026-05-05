package ru.culturalcenter.repository;

import ru.culturalcenter.model.entities.Booking;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends GenericRepository<Booking, Long> {
    Optional<Booking> findByIdWithDetails(Long bookingId);

    List<Booking> findByUserId(Long userId);

    List<Booking> findByEventId(Long eventId);

    List<Booking> findAllWithDetails();

    boolean existsAttendedByUserAndEvent(Long userId, Long eventId);

    /** Бронирования с выручкой (статус CONFIRMED/ATTENDED/PAID) за период по createdAt. */
    List<Booking> findRevenueBookingsInPeriod(LocalDateTime from, LocalDateTime to);

    /** Все бронирования (не CANCELLED/REJECTED) для мероприятий в периоде — для загруженности площадок. */
    List<Booking> findActiveBookingsByEventStartInPeriod(LocalDateTime from, LocalDateTime to);
}

