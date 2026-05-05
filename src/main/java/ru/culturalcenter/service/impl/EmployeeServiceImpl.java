package ru.culturalcenter.service.impl;

import ru.culturalcenter.model.entities.Employee;
import ru.culturalcenter.model.entities.User;
import ru.culturalcenter.repository.RepositoryFactory;
import ru.culturalcenter.service.EmployeeService;

import java.util.List;
import java.util.Objects;

public final class EmployeeServiceImpl implements EmployeeService {
    private final RepositoryFactory repositories;

    public EmployeeServiceImpl(RepositoryFactory repositories) {
        this.repositories = Objects.requireNonNull(repositories, "repositories");
    }

    @Override
    public Employee createEmployee(String fullName, String position, String phone, String email) {
        if (fullName == null || fullName.isBlank()) throw new RuntimeException("fullName is required");
        if (position == null || position.isBlank()) throw new RuntimeException("position is required");
        ValidationUtils.requireEmail(email, "email");
        ValidationUtils.requirePhone(phone, "phone");
        Employee e = new Employee();
        e.setFullName(fullName);
        e.setPosition(position);
        e.setPhone(phone);
        e.setEmail(email);
        return repositories.employees().save(e);
    }

    @Override
    public Employee updateEmployee(Long employeeId, String fullName, String position, String phone, String email) {
        Employee e = repositories.employees().findById(employeeId)
                .orElseThrow(() -> new RuntimeException("Employee not found: " + employeeId));
        if (fullName != null && !fullName.isBlank()) e.setFullName(fullName);
        if (position != null && !position.isBlank()) e.setPosition(position);
        if (phone != null) {
            ValidationUtils.requirePhone(phone, "phone");
            e.setPhone(phone);
        }
        if (email != null && !email.isBlank()) {
            ValidationUtils.requireEmail(email, "email");
            e.setEmail(email);
        }
        return repositories.employees().save(e);
    }

    @Override
    public void deleteEmployee(Long employeeId) {
        Employee e = repositories.employees().findById(employeeId)
                .orElseThrow(() -> new RuntimeException("Employee not found: " + employeeId));
        repositories.employees().delete(e);
    }

    @Override
    public List<Employee> getAllEmployees() {
        return repositories.employees().findAll();
    }

    @Override
    public Employee linkUser(Long employeeId, Long userId) {
        Employee employee = repositories.employees().findById(employeeId)
                .orElseThrow(() -> new RuntimeException("Сотрудник не найден: " + employeeId));
        User user = repositories.users().findById(userId)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден: " + userId));

        boolean alreadyLinked = repositories.employees().findAll().stream()
                .anyMatch(e -> e.getLinkedUser() != null
                        && Objects.equals(e.getLinkedUser().getUserId(), userId)
                        && !Objects.equals(e.getEmployeeId(), employeeId));
        if (alreadyLinked) {
            throw new RuntimeException("Пользователь уже привязан к другому сотруднику");
        }

        employee.setLinkedUser(user);
        return repositories.employees().save(employee);
    }
}

