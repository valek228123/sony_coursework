package ru.culturalcenter.repository.impl;

import ru.culturalcenter.model.entities.ServiceCategory;
import ru.culturalcenter.repository.HibernateUtil;
import ru.culturalcenter.repository.ServiceCategoryRepository;

public final class JpaServiceCategoryRepository extends JpaGenericRepository<ServiceCategory, Long> implements ServiceCategoryRepository {
    public JpaServiceCategoryRepository(HibernateUtil hibernate) {
        super(hibernate, ServiceCategory.class);
    }
}

