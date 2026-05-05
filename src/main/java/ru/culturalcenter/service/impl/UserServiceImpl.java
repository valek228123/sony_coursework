package ru.culturalcenter.service.impl;

import ru.culturalcenter.model.entities.Role;
import ru.culturalcenter.model.entities.RoleName;
import ru.culturalcenter.model.entities.User;
import ru.culturalcenter.repository.RepositoryFactory;
import ru.culturalcenter.service.UserService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

public final class UserServiceImpl implements UserService {
    private final RepositoryFactory repositories;

    public UserServiceImpl(RepositoryFactory repositories) {
        this.repositories = Objects.requireNonNull(repositories, "repositories");
    }

    @Override
    public User getUserById(Long userId) {
        if (userId == null) {
            throw new RuntimeException("userId is required");
        }
        return repositories.users()
                .findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found: " + userId));
    }

    @Override
    public List<User> getAllUsers() {
        return repositories.users().findAll();
    }

    @Override
    public User createUser(String login, String password, String email, String fullName, String phone, RoleName roleName, boolean active) {
        if (login == null || login.isBlank()) throw new RuntimeException("login is required");
        if (login.length() < 3 || login.length() > 60) throw new RuntimeException("login must be between 3 and 60 characters");
        ValidationUtils.requirePassword(password);
        ValidationUtils.requireEmail(email, "email");
        if (fullName == null || fullName.isBlank()) throw new RuntimeException("fullName is required");
        if (roleName == null) throw new RuntimeException("role is required");
        ValidationUtils.requirePhone(phone, "phone");
        if (repositories.users().findByLogin(login).isPresent()) throw new RuntimeException("User login already exists");

        Role role = repositories.roles()
                .findByRoleName(roleName)
                .orElseThrow(() -> new RuntimeException("Role not found: " + roleName));

        User user = new User();
        user.setLogin(login);
        user.setPasswordHash(org.mindrot.jbcrypt.BCrypt.hashpw(password, org.mindrot.jbcrypt.BCrypt.gensalt()));
        user.setEmail(email);
        user.setFullName(fullName);
        user.setPhone(phone);
        user.setCreatedAt(LocalDateTime.now());
        user.setActive(active);
        user.setRole(role);
        return repositories.users().save(user);
    }

    @Override
    public User updateUser(Long userId, String email, String fullName, String phone, RoleName roleName, Boolean active) {
        User user = getUserById(userId);
        if (email != null && !email.isBlank()) {
            ValidationUtils.requireEmail(email, "email");
            user.setEmail(email);
        }
        if (fullName != null && !fullName.isBlank()) user.setFullName(fullName);
        if (phone != null) ValidationUtils.requirePhone(phone, "phone");
        user.setPhone(phone);
        if (active != null) user.setActive(active);
        if (roleName != null) {
            Role role = repositories.roles()
                    .findByRoleName(roleName)
                    .orElseThrow(() -> new RuntimeException("Role not found: " + roleName));
            user.setRole(role);
        }
        return repositories.users().save(user);
    }

    @Override
    public void deleteUser(Long userId) {
        User user = getUserById(userId);
        repositories.users().delete(user);
    }
}

