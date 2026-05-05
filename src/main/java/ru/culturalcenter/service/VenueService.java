package ru.culturalcenter.service;

import ru.culturalcenter.model.entities.Venue;

import java.util.List;

public interface VenueService {
    Venue createVenue(String name, String address, int capacity, String description);

    Venue updateVenue(Long venueId, String name, String address, Integer capacity, String description);

    void deleteVenue(Long venueId);

    List<Venue> getAllVenues();
}

