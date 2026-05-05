package ru.culturalcenter.service;

import ru.culturalcenter.model.entities.Review;

import java.util.List;

public interface ReviewService {
    Review createReview(Long userId, Long eventId, int rating, String comment);

    Review createReview(Long userId, Long eventId, int rating);

    List<Review> listAll();
}

