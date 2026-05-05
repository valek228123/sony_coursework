package ru.culturalcenter.repository.impl;

import ru.culturalcenter.model.entities.Employee;
import ru.culturalcenter.repository.EmployeeRepository;
import ru.culturalcenter.repository.HibernateUtil;

public final class JpaEmployeeRepository extends JpaGenericRepository<Employee, Long> implements EmployeeRepository {
    public JpaEmployeeRepository(HibernateUtil hibernate) {
        super(hibernate, Employee.class);
    }
}

