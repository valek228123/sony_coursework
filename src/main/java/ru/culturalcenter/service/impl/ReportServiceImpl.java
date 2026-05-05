package ru.culturalcenter.service.impl;

import ru.culturalcenter.model.entities.Booking;
import ru.culturalcenter.model.entities.Event;
import ru.culturalcenter.model.entities.Review;
import ru.culturalcenter.model.entities.Venue;
import ru.culturalcenter.repository.RepositoryFactory;
import ru.culturalcenter.service.ReportService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

public final class ReportServiceImpl implements ReportService {
    private final RepositoryFactory repositories;

    public ReportServiceImpl(RepositoryFactory repositories) {
        this.repositories = Objects.requireNonNull(repositories, "repositories");
    }

    @Override
    public Map<String, Object> getSummaryReport() {
        return Map.of(
                "usersCount",    repositories.users().findAll().size(),
                "eventsCount",   repositories.events().findAll().size(),
                "bookingsCount", repositories.bookings().findAll().size(),
                "reviewsCount",  repositories.reviews().findAll().size()
        );
    }

    @Override
    public Map<String, Object> generateReport(LocalDate from, LocalDate to) {
        LocalDateTime dtFrom = from.atStartOfDay();
        LocalDateTime dtTo   = to.atTime(LocalTime.MAX);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("venueStats",   buildVenueStats(dtFrom, dtTo));
        result.put("totalRevenue", buildRevenue(dtFrom, dtTo, result));
        result.put("reviewStats",  buildReviewStats(dtFrom, dtTo));
        return result;
    }

    // ── Venue stats ───────────────────────────────────────────────────────────

    private List<Map<String, Object>> buildVenueStats(LocalDateTime from, LocalDateTime to) {
        List<Event> events = repositories.events().findByStartInPeriod(from, to);
        List<Booking> activeBookings = repositories.bookings().findActiveBookingsByEventStartInPeriod(from, to);

        // seats per eventId
        Map<Long, Integer> seatsPerEvent = new HashMap<>();
        for (Booking b : activeBookings) {
            if (b.getEvent() != null) {
                seatsPerEvent.merge(b.getEvent().getEventId(), b.getSeatsCount(), Integer::sum);
            }
        }

        // group events by venue
        Map<Long, List<Event>> byVenue = events.stream()
                .filter(e -> e.getVenue() != null)
                .collect(Collectors.groupingBy(e -> e.getVenue().getVenueId()));

        List<Map<String, Object>> venueStats = new ArrayList<>();
        for (Map.Entry<Long, List<Event>> entry : byVenue.entrySet()) {
            List<Event> ve = entry.getValue();
            Venue venue = ve.get(0).getVenue();
            int totalSeats = ve.stream()
                    .mapToInt(e -> seatsPerEvent.getOrDefault(e.getEventId(), 0))
                    .sum();

            Map<String, Object> stat = new LinkedHashMap<>();
            stat.put("venueId",     venue.getVenueId());
            stat.put("venueName",   venue.getName());
            stat.put("eventCount",  ve.size());
            stat.put("totalSeats",  totalSeats);
            venueStats.add(stat);
        }
        venueStats.sort(Comparator.comparingInt(m -> -((int) m.get("eventCount"))));
        return venueStats;
    }

    // ── Revenue ───────────────────────────────────────────────────────────────

    private BigDecimal buildRevenue(LocalDateTime from, LocalDateTime to, Map<String, Object> result) {
        List<Booking> revenueBookings = repositories.bookings().findRevenueBookingsInPeriod(from, to);

        BigDecimal total = revenueBookings.stream()
                .map(b -> b.getTotalPrice() != null ? b.getTotalPrice() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // top-5 events by revenue
        Map<Long, BigDecimal[]> perEvent = new LinkedHashMap<>();
        for (Booking b : revenueBookings) {
            if (b.getEvent() == null) continue;
            Long eid = b.getEvent().getEventId();
            BigDecimal[] acc = perEvent.computeIfAbsent(eid, k -> new BigDecimal[]{BigDecimal.ZERO, null});
            acc[0] = acc[0].add(b.getTotalPrice() != null ? b.getTotalPrice() : BigDecimal.ZERO);
            acc[1] = null; // placeholder, title resolved below
        }

        // build top-5 list with titles
        Map<Long, String> titleMap = revenueBookings.stream()
                .filter(b -> b.getEvent() != null)
                .collect(Collectors.toMap(
                        b -> b.getEvent().getEventId(),
                        b -> b.getEvent().getTitle(),
                        (a, b) -> a));

        List<Map<String, Object>> topEvents = perEvent.entrySet().stream()
                .map(e -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("eventId",  e.getKey());
                    m.put("title",    titleMap.getOrDefault(e.getKey(), "—"));
                    m.put("revenue",  e.getValue()[0]);
                    return m;
                })
                .sorted((a, b) -> ((BigDecimal) b.get("revenue")).compareTo((BigDecimal) a.get("revenue")))
                .limit(5)
                .collect(Collectors.toList());

        result.put("topEvents", topEvents);
        return total;
    }

    // ── Review stats ──────────────────────────────────────────────────────────

    private Map<String, Object> buildReviewStats(LocalDateTime from, LocalDateTime to) {
        List<Review> reviews = repositories.reviews().findInPeriod(from, to);

        Map<String, Object> stats = new LinkedHashMap<>();
        int count = reviews.size();
        stats.put("count", count);

        if (count == 0) {
            stats.put("avgRating", null);
            stats.put("distribution", Map.of(1, 0, 2, 0, 3, 0, 4, 0, 5, 0));
            return stats;
        }

        double avg = reviews.stream().mapToInt(Review::getRating).average().orElse(0);
        stats.put("avgRating", BigDecimal.valueOf(avg).setScale(1, RoundingMode.HALF_UP));

        Map<Integer, Long> dist = reviews.stream()
                .collect(Collectors.groupingBy(Review::getRating, Collectors.counting()));
        Map<Integer, Integer> distribution = new LinkedHashMap<>();
        for (int i = 1; i <= 5; i++) {
            distribution.put(i, dist.getOrDefault(i, 0L).intValue());
        }
        stats.put("distribution", distribution);
        return stats;
    }
}
