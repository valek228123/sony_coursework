package ru.culturalcenter.service.impl;

import ru.culturalcenter.model.entities.Event;
import ru.culturalcenter.model.entities.Review;
import ru.culturalcenter.model.entities.User;
import ru.culturalcenter.repository.RepositoryFactory;
import ru.culturalcenter.service.ReviewService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

public final class ReviewServiceImpl implements ReviewService {
    private final RepositoryFactory repositories;

    public ReviewServiceImpl(RepositoryFactory repositories) {
        this.repositories = Objects.requireNonNull(repositories, "repositories");
    }

    @Override
    public Review createReview(Long userId, Long eventId, int rating, String comment) {
        if (rating < 1 || rating > 5) throw new RuntimeException("Оценка должна быть от 1 до 5");

        if (!repositories.bookings().existsAttendedByUserAndEvent(userId, eventId)) {
            throw new RuntimeException("Можно оставить отзыв только по посещённому мероприятию");
        }
        if (repositories.reviews().existsByUserIdAndEventId(userId, eventId)) {
            throw new RuntimeException("Вы уже оставляли отзыв на это мероприятие");
        }

        User user = repositories.users().findById(userId)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));
        Event event = repositories.events().findById(eventId)
                .orElseThrow(() -> new RuntimeException("Мероприятие не найдено"));

        Review review = new Review();
        review.setUser(user);
        review.setEvent(event);
        review.setRating(rating);
        review.setComment(comment);
        review.setCreatedAt(LocalDateTime.now());
        return repositories.reviews().save(review);
    }

    @Override
    public Review createReview(Long userId, Long eventId, int rating) {
        return createReview(userId, eventId, rating, null);
    }

    public List<Review> listAll() {
        return repositories.reviews().findAllWithDetails();
    }
}

