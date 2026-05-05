package ru.culturalcenter.repository.impl;

import ru.culturalcenter.model.entities.Service;
import ru.culturalcenter.repository.HibernateUtil;
import ru.culturalcenter.repository.ServiceRepository;

public final class JpaServiceRepository extends JpaGenericRepository<Service, Long> implements ServiceRepository {
    public JpaServiceRepository(HibernateUtil hibernate) {
        super(hibernate, Service.class);
    }
}

