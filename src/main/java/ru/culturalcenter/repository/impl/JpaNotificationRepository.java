package ru.culturalcenter.repository.impl;

import ru.culturalcenter.model.entities.Notification;
import ru.culturalcenter.repository.HibernateUtil;
import ru.culturalcenter.repository.NotificationRepository;

public final class JpaNotificationRepository extends JpaGenericRepository<Notification, Long> implements NotificationRepository {
    public JpaNotificationRepository(HibernateUtil hibernate) {
        super(hibernate, Notification.class);
    }
}

