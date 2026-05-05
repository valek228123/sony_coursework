package ru.culturalcenter.repository.impl;

import ru.culturalcenter.model.entities.Venue;
import ru.culturalcenter.repository.HibernateUtil;
import ru.culturalcenter.repository.VenueRepository;

public final class JpaVenueRepository extends JpaGenericRepository<Venue, Long> implements VenueRepository {
    public JpaVenueRepository(HibernateUtil hibernate) {
        super(hibernate, Venue.class);
    }
}

