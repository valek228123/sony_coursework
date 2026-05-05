package ru.culturalcenter.repository.impl;

import ru.culturalcenter.model.entities.Booking;
import ru.culturalcenter.model.entities.BookingStatus;
import ru.culturalcenter.repository.BookingRepository;
import ru.culturalcenter.repository.HibernateUtil;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public final class JpaBookingRepository extends JpaGenericRepository<Booking, Long> implements BookingRepository {
    public JpaBookingRepository(HibernateUtil hibernate) {
        super(hibernate, Booking.class);
    }

    @Override
    public Optional<Booking> findByIdWithDetails(Long bookingId) {
        return tx(em -> em.createQuery(
                        "select b from Booking b join fetch b.user join fetch b.event " +
                        "where b.bookingId = :id",
                        Booking.class)
                .setParameter("id", bookingId)
                .getResultStream()
                .findFirst());
    }

    @Override
    public List<Booking> findByUserId(Long userId) {
        return tx(em -> em.createQuery(
                        "select b from Booking b join fetch b.user join fetch b.event " +
                        "where b.user.userId = :userId order by b.createdAt desc",
                        Booking.class)
                .setParameter("userId", userId)
                .getResultList());
    }

    @Override
    public List<Booking> findByEventId(Long eventId) {
        return tx(em -> em.createQuery(
                        "select b from Booking b join fetch b.user join fetch b.event " +
                        "where b.event.eventId = :eventId order by b.createdAt desc",
                        Booking.class)
                .setParameter("eventId", eventId)
                .getResultList());
    }

    @Override
    public List<Booking> findAllWithDetails() {
        return tx(em -> em.createQuery(
                        "select b from Booking b join fetch b.user join fetch b.event order by b.createdAt desc",
                        Booking.class)
                .getResultList());
    }

    @Override
    public List<Booking> findRevenueBookingsInPeriod(LocalDateTime from, LocalDateTime to) {
        return tx(em -> em.createQuery(
                        "select b from Booking b join fetch b.event e " +
                                "where b.createdAt >= :from and b.createdAt <= :to " +
                                "and b.status in (:s1, :s2, :s3) " +
                                "order by b.createdAt desc",
                        Booking.class)
                .setParameter("from", from)
                .setParameter("to",   to)
                .setParameter("s1", BookingStatus.CONFIRMED)
                .setParameter("s2", BookingStatus.ATTENDED)
                .setParameter("s3", BookingStatus.PAID)
                .getResultList());
    }

    @Override
    public List<Booking> findActiveBookingsByEventStartInPeriod(LocalDateTime from, LocalDateTime to) {
        return tx(em -> em.createQuery(
                        "select b from Booking b join fetch b.event e join fetch e.venue " +
                                "where e.startDateTime >= :from and e.startDateTime <= :to " +
                                "and b.status not in (:s1, :s2) " +
                                "order by e.startDateTime asc",
                        Booking.class)
                .setParameter("from", from)
                .setParameter("to",   to)
                .setParameter("s1", BookingStatus.CANCELLED)
                .setParameter("s2", BookingStatus.REJECTED)
                .getResultList());
    }

    @Override
    public boolean existsAttendedByUserAndEvent(Long userId, Long eventId) {
        return tx(em -> em.createQuery(
                        "select count(b) from Booking b " +
                                "where b.user.userId = :userId " +
                                "and b.event.eventId = :eventId " +
                                "and b.status = :status",
                        Long.class)
                .setParameter("userId", userId)
                .setParameter("eventId", eventId)
                .setParameter("status", ru.culturalcenter.model.entities.BookingStatus.ATTENDED)
                .getSingleResult() > 0);
    }
}

