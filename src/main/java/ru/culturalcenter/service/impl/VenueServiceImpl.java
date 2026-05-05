package ru.culturalcenter.service.impl;

import ru.culturalcenter.model.entities.Venue;
import ru.culturalcenter.repository.RepositoryFactory;
import ru.culturalcenter.service.VenueService;

import java.util.List;
import java.util.Objects;

public final class VenueServiceImpl implements VenueService {
    private final RepositoryFactory repositories;

    public VenueServiceImpl(RepositoryFactory repositories) {
        this.repositories = Objects.requireNonNull(repositories, "repositories");
    }

    @Override
    public Venue createVenue(String name, String address, int capacity, String description) {
        if (name == null || name.isBlank()) throw new RuntimeException("name is required");
        if (address == null || address.isBlank()) throw new RuntimeException("address is required");
        if (capacity <= 0) throw new RuntimeException("capacity must be > 0");
        Venue v = new Venue();
        v.setName(name);
        v.setAddress(address);
        v.setCapacity(capacity);
        v.setDescription(description);
        return repositories.venues().save(v);
    }

    @Override
    public Venue updateVenue(Long venueId, String name, String address, Integer capacity, String description) {
        Venue v = repositories.venues().findById(venueId)
                .orElseThrow(() -> new RuntimeException("Venue not found: " + venueId));
        if (name != null && !name.isBlank()) v.setName(name);
        if (address != null && !address.isBlank()) v.setAddress(address);
        if (capacity != null) {
            if (capacity <= 0) throw new RuntimeException("capacity must be > 0");
            v.setCapacity(capacity);
        }
        if (description != null) v.setDescription(description);
        return repositories.venues().save(v);
    }

    @Override
    public void deleteVenue(Long venueId) {
        Venue v = repositories.venues().findById(venueId)
                .orElseThrow(() -> new RuntimeException("Venue not found: " + venueId));
        repositories.venues().delete(v);
    }

    @Override
    public List<Venue> getAllVenues() {
        return repositories.venues().findAll();
    }
}

