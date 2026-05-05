package ru.culturalcenter.service;

import ru.culturalcenter.model.entities.User;

/**
 * Auth use-cases (business-logic).
 */
public interface AuthService {
    /**
     * @throws RuntimeException if user not found or password mismatch
     */
    User login(String login, String password);

    /**
     * Register a new user with role CLIENT.
     *
     * @throws RuntimeException on validation errors or duplicates
     */
    User register(RegisterRequest request);
}

