package ru.culturalcenter.controller;

import ru.culturalcenter.model.entities.RoleName;
import ru.culturalcenter.model.entities.User;
import ru.culturalcenter.repository.UserRepository;

import java.util.Arrays;
import java.util.Objects;

public final class AuthGuard {
    private final UserRepository users;

    public AuthGuard(UserRepository users) {
        this.users = Objects.requireNonNull(users, "users");
    }

    public User requireRole(Long userId, RoleName... allowedRoles) {
        if (userId == null) {
            throw new RuntimeException("Доступ запрещён: пользователь не найден или заблокирован");
        }

        User user = users.findById(userId).orElse(null);
        if (user == null || !user.isActive()) {
            throw new RuntimeException("Доступ запрещён: пользователь не найден или заблокирован");
        }

        RoleName roleName = user.getRole() != null ? user.getRole().getRoleName() : null;
        if (roleName == null || allowedRoles == null || allowedRoles.length == 0) {
            throw new RuntimeException("Доступ запрещён: недостаточно прав");
        }

        boolean ok = Arrays.stream(allowedRoles).anyMatch(r -> r == roleName);
        if (!ok) {
            throw new RuntimeException("Доступ запрещён: недостаточно прав");
        }

        return user;
    }
}

