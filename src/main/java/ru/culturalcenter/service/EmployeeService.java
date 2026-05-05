package ru.culturalcenter.service;

import ru.culturalcenter.model.entities.Employee;

import java.util.List;

public interface EmployeeService {
    Employee createEmployee(String fullName, String position, String phone, String email);

    Employee updateEmployee(Long employeeId, String fullName, String position, String phone, String email);

    void deleteEmployee(Long employeeId);

    List<Employee> getAllEmployees();

    Employee linkUser(Long employeeId, Long userId);
}

