package ru.culturalcenter.repository.impl;

import ru.culturalcenter.model.entities.Review;
import ru.culturalcenter.repository.HibernateUtil;
import ru.culturalcenter.repository.ReviewRepository;

import java.time.LocalDateTime;
import java.util.List;

public final class JpaReviewRepository extends JpaGenericRepository<Review, Long> implements ReviewRepository {
    public JpaReviewRepository(HibernateUtil hibernate) {
        super(hibernate, Review.class);
    }

    @Override
    public List<Review> findInPeriod(LocalDateTime from, LocalDateTime to) {
        return tx(em -> em.createQuery(
                        "select r from Review r " +
                                "where r.createdAt >= :from and r.createdAt <= :to",
                        Review.class)
                .setParameter("from", from)
                .setParameter("to",   to)
                .getResultList());
    }

    @Override
    public List<Review> findAllWithDetails() {
        return tx(em -> em.createQuery(
                        "select r from Review r " +
                                "join fetch r.user " +
                                "join fetch r.event " +
                                "order by r.createdAt desc",
                        Review.class)
                .getResultList());
    }

    @Override
    public boolean existsByUserIdAndEventId(Long userId, Long eventId) {
        return tx(em -> em.createQuery(
                        "select count(r) from Review r " +
                                "where r.user.userId = :userId and r.event.eventId = :eventId",
                        Long.class)
                .setParameter("userId", userId)
                .setParameter("eventId", eventId)
                .getSingleResult() > 0);
    }
}

