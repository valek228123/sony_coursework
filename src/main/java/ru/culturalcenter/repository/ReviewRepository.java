package ru.culturalcenter.repository;

import ru.culturalcenter.model.entities.Review;

import java.time.LocalDateTime;
import java.util.List;

public interface ReviewRepository extends GenericRepository<Review, Long> {
    boolean existsByUserIdAndEventId(Long userId, Long eventId);

    List<Review> findInPeriod(LocalDateTime from, LocalDateTime to);

    List<Review> findAllWithDetails();
}

