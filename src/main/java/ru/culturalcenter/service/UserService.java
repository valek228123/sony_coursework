package ru.culturalcenter.service;

import ru.culturalcenter.model.entities.RoleName;
import ru.culturalcenter.model.entities.User;

import java.util.List;

public interface UserService {
    User getUserById(Long userId);

    List<User> getAllUsers();

    User createUser(String login, String password, String email, String fullName, String phone, RoleName roleName, boolean active);

    User updateUser(Long userId, String email, String fullName, String phone, RoleName roleName, Boolean active);

    void deleteUser(Long userId);
}

