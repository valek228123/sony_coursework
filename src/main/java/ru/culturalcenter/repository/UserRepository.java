package ru.culturalcenter.repository;

import ru.culturalcenter.model.entities.User;

import java.util.Optional;

public interface UserRepository extends GenericRepository<User, Long> {
    Optional<User> findByLogin(String login);
}

