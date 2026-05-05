package ru.culturalcenter.service.impl;

import org.mindrot.jbcrypt.BCrypt;
import ru.culturalcenter.model.entities.Role;
import ru.culturalcenter.model.entities.RoleName;
import ru.culturalcenter.model.entities.User;
import ru.culturalcenter.repository.RepositoryFactory;
import ru.culturalcenter.service.AuthService;
import ru.culturalcenter.service.RegisterRequest;

import java.time.LocalDateTime;
import java.util.Objects;

public final class AuthServiceImpl implements AuthService {
    private final RepositoryFactory repositories;

    public AuthServiceImpl(RepositoryFactory repositories) {
        this.repositories = Objects.requireNonNull(repositories, "repositories");
    }

    @Override
    public User login(String login, String password) {
        if (login == null || login.isBlank()) {
            throw new RuntimeException("Логин обязателен");
        }
        if (password == null) {
            throw new RuntimeException("Пароль обязателен");
        }

        User user = repositories.users()
                .findByLogin(login)
                .orElseThrow(() -> new RuntimeException("Неверный логин или пароль"));

        if (!BCrypt.checkpw(password, user.getPasswordHash())) {
            throw new RuntimeException("Неверный логин или пароль");
        }

        return user;
    }

    @Override
    public User register(RegisterRequest request) {
        if (request == null) {
            throw new RuntimeException("Request is required");
        }
        String login = request.getLogin();
        String password = request.getPassword();
        String email = request.getEmail();
        String fullName = request.getFullName();
        String phone = request.getPhone();

        if (login == null || login.isBlank()) {
            throw new RuntimeException("Логин обязателен");
        }
        if (login.length() < 3 || login.length() > 60) {
            throw new RuntimeException("Логин должен содержать от 3 до 60 символов");
        }
        ValidationUtils.requirePassword(password);
        ValidationUtils.requireEmail(email, "Email");
        if (fullName == null || fullName.isBlank()) {
            throw new RuntimeException("Имя обязательно");
        }
        ValidationUtils.requirePhone(phone, "Телефон");

        boolean exists = repositories.users().findByLogin(login).isPresent();
        if (exists) {
            throw new RuntimeException("Пользователь с таким логином уже существует");
        }

        Role clientRole = repositories.roles()
                .findByRoleName(RoleName.CLIENT)
                .orElseThrow(() -> new RuntimeException("Роль CLIENT не найдена в БД"));

        User user = new User();
        user.setLogin(login);
        user.setPasswordHash(BCrypt.hashpw(password, BCrypt.gensalt()));
        user.setEmail(email);
        user.setFullName(fullName);
        user.setPhone(phone);
        user.setCreatedAt(LocalDateTime.now());
        user.setActive(true);
        user.setRole(clientRole);

        return repositories.users().save(user);
    }
}

