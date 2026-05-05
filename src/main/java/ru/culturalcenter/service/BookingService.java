package ru.culturalcenter.service;

import ru.culturalcenter.model.entities.Booking;
import ru.culturalcenter.model.entities.BookingStatus;

import java.util.List;

public interface BookingService {
    /**
     * Full booking creation logic with capacity checks.
     *
     * @throws RuntimeException on validation errors / missing entities / no seats
     */
    Booking createBooking(Long userId, Long eventId, int seatsCount);

    Booking getBookingById(Long bookingId);

    List<Booking> getBookingsByUser(Long userId);

    List<Booking> getAllBookings();

    Booking confirmBooking(Long bookingId);

    Booking rejectBooking(Long bookingId);

    Booking cancelBooking(Long bookingId);

    Booking manageBookingStatus(Long bookingId, BookingStatus status);

    Booking markAttendance(Long bookingId);

    Booking rescheduleBooking(Long bookingId, Long newEventId);

    List<Booking> getBookingsByEvent(Long eventId);
}

