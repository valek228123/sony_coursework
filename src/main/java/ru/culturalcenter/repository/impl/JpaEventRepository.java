package ru.culturalcenter.repository.impl;

import ru.culturalcenter.model.entities.Event;
import ru.culturalcenter.model.entities.EventStatus;
import ru.culturalcenter.repository.EventRepository;
import ru.culturalcenter.repository.HibernateUtil;

import java.time.LocalDateTime;
import java.util.List;

public final class JpaEventRepository extends JpaGenericRepository<Event, Long> implements EventRepository {
    public JpaEventRepository(HibernateUtil hibernate) {
        super(hibernate, Event.class);
    }

    @Override
    public List<Event> findAvailableEvents() {
        return tx(em -> em.createQuery(
                        "select e from Event e " +
                                "left join fetch e.venue " +
                                "left join fetch e.employee " +
                                "where e.currentBookings < e.maxCapacity " +
                                "and e.status = :status " +
                                "order by e.startDateTime asc",
                        Event.class)
                .setParameter("status", EventStatus.ACTIVE)
                .getResultList());
    }

    @Override
    public List<Event> findAllWithDetails() {
        return tx(em -> em.createQuery(
                        "select e from Event e " +
                                "left join fetch e.venue " +
                                "left join fetch e.employee " +
                                "order by e.startDateTime asc",
                        Event.class)
                .getResultList());
    }

    @Override
    public List<Event> findByStartInPeriod(LocalDateTime from, LocalDateTime to) {
        return tx(em -> em.createQuery(
                        "select e from Event e left join fetch e.venue " +
                                "where e.startDateTime >= :from and e.startDateTime <= :to " +
                                "order by e.startDateTime asc",
                        Event.class)
                .setParameter("from", from)
                .setParameter("to",   to)
                .getResultList());
    }

    @Override
    public List<Event> findByLinkedUserId(Long userId) {
        return tx(em -> em.createQuery(
                        "select e from Event e " +
                                "left join fetch e.venue " +
                                "join fetch e.employee emp " +
                                "where emp.linkedUser.userId = :userId " +
                                "order by e.startDateTime asc",
                        Event.class)
                .setParameter("userId", userId)
                .getResultList());
    }
}

