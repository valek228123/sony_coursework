package ru.culturalcenter.controller;

import ru.culturalcenter.model.protocol.Request;
import ru.culturalcenter.model.protocol.Response;
import ru.culturalcenter.model.entities.Booking;
import ru.culturalcenter.model.entities.BookingStatus;
import ru.culturalcenter.model.entities.Employee;
import ru.culturalcenter.model.entities.Event;
import ru.culturalcenter.model.entities.EventStatus;
import ru.culturalcenter.model.entities.RoleName;
import ru.culturalcenter.model.entities.Review;
import ru.culturalcenter.model.entities.User;
import ru.culturalcenter.model.entities.Venue;
import ru.culturalcenter.service.CulturalCenterService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Слой controller: принимает Request и решает, какой use-case вызвать.
 * Здесь только маршрутизация (без реализации бизнес-логики).
 */
public final class RequestController {
    private final CulturalCenterService service;
    private final AuthGuard guard;

    public RequestController(CulturalCenterService service, AuthGuard guard) {
        this.service = Objects.requireNonNull(service, "service");
        this.guard = Objects.requireNonNull(guard, "guard");
    }

    public Response handle(Request request) {
        try {
            if (request == null || request.getAction() == null || request.getAction().isBlank()) {
                return Response.error(null, "BAD_REQUEST", "Отсутствует действие");
            }

            String action = request.getAction();
            String requestId = request.getRequestId();
            Map<String, Object> data = request.getPayload(); // supports both "payload" and "data"
            Long currentUserId = request.getUserId(); // required for all non-auth actions

            return switch (action) {
                case "ping" -> Response.ok(requestId, Map.of("pong", true));

                // === AUTH ===
                case "auth.login" -> {
                    String login = readString(data, "login", true);
                    String password = readString(data, "password", true);
                    User user = service.auth().login(login, password);
                    yield Response.ok(requestId, Map.of("user", toUserDto(user)));
                }
                case "auth.register" -> {
                    String login = readString(data, "login", true);
                    String password = readString(data, "password", true);
                    String email = readString(data, "email", true);
                    String fullName = readString(data, "fullName", true);
                    String phone = readString(data, "phone", false);
                    User user = service.auth().register(new ru.culturalcenter.service.RegisterRequest(
                            login, password, email, fullName, phone
                    ));
                    yield Response.ok(requestId, Map.of("user", toUserDto(user)));
                }

                // === EVENTS ===
                case "event.list" -> {
                    guard.requireRole(currentUserId, RoleName.ADMIN, RoleName.EMPLOYEE);
                    List<Event> events = service.events().getAllEvents();
                    yield Response.ok(requestId, Map.of("events", events.stream().map(RequestController::toEventDtoFull).toList()));
                }
                case "event.available" -> {
                    guard.requireRole(currentUserId, RoleName.CLIENT, RoleName.EMPLOYEE, RoleName.ADMIN);
                    List<Event> events = service.events().getAvailableEvents();
                    yield Response.ok(requestId, Map.of("events", events.stream().map(RequestController::toEventDto).toList()));
                }
                case "event.get" -> {
                    guard.requireRole(currentUserId, RoleName.CLIENT, RoleName.EMPLOYEE, RoleName.ADMIN);
                    Long eventId = readLong(data, "eventId", true);
                    Event event = service.events().getEventById(eventId);
                    yield Response.ok(requestId, Map.of("event", toEventDto(event)));
                }
                case "event.create" -> {
                    guard.requireRole(currentUserId, RoleName.ADMIN);
                    Event event = service.events().createEvent(
                            readString(data, "title", true),
                            readString(data, "type", true),
                            readString(data, "description", false),
                            readDateTime(data, "startDateTime", true),
                            readInt(data, "durationMinutes", true),
                            readInt(data, "maxCapacity", true),
                            readBigDecimal(data, "price", true),
                            readEnum(data, "status", EventStatus.class, false, EventStatus.ACTIVE),
                            readLong(data, "venueId", true),
                            readLong(data, "employeeId", true)
                    );
                    yield Response.ok(requestId, Map.of("event", toEventDto(event)));
                }
                case "event.update" -> {
                    guard.requireRole(currentUserId, RoleName.ADMIN);
                    Long eventId = readLong(data, "eventId", true);
                    Event event = service.events().updateEvent(
                            eventId,
                            readString(data, "title", false),
                            readString(data, "type", false),
                            readString(data, "description", false),
                            readDateTime(data, "startDateTime", false),
                            readIntObj(data, "durationMinutes"),
                            readIntObj(data, "maxCapacity"),
                            readBigDecimal(data, "price", false),
                            readEnum(data, "status", EventStatus.class, false, null),
                            readLong(data, "venueId", false),
                            readLong(data, "employeeId", false)
                    );
                    yield Response.ok(requestId, Map.of("event", toEventDto(event)));
                }
                case "event.delete" -> {
                    guard.requireRole(currentUserId, RoleName.ADMIN);
                    Long eventId = readLong(data, "eventId", true);
                    service.events().deleteEvent(eventId);
                    yield Response.ok(requestId, Map.of("deleted", true));
                }

                // === BOOKING ===
                case "booking.list" -> {
                    guard.requireRole(currentUserId, RoleName.EMPLOYEE, RoleName.ADMIN);
                    List<Booking> bookings = service.bookings().getAllBookings();
                    yield Response.ok(requestId, Map.of("bookings", bookings.stream().map(RequestController::toBookingDtoFull).toList()));
                }
                case "booking.create" -> {
                    guard.requireRole(currentUserId, RoleName.CLIENT, RoleName.EMPLOYEE, RoleName.ADMIN);
                    Long userId = readLong(data, "userId", true);
                    if (!Objects.equals(currentUserId, userId)) {
                        throw new RuntimeException("Доступ запрещён: недостаточно прав");
                    }
                    Long eventId = readLong(data, "eventId", true);
                    int seatsCount = readInt(data, "seatsCount", true);
                    Booking booking = service.bookings().createBooking(userId, eventId, seatsCount);
                    yield Response.ok(requestId, Map.of(
                            "bookingId", booking.getBookingId(),
                            "bookingStatus", booking.getStatus(),
                            "totalPrice", booking.getTotalPrice()
                    ));
                }
                case "booking.cancel" -> {
                    guard.requireRole(currentUserId, RoleName.CLIENT, RoleName.EMPLOYEE, RoleName.ADMIN);
                    Long bookingId = readLong(data, "bookingId", true);
                    Booking booking = service.bookings().getBookingById(bookingId);
                    if (!Objects.equals(currentUserId, booking.getUser().getUserId())) {
                        throw new RuntimeException("Доступ запрещён: недостаточно прав");
                    }
                    Booking cancelled = service.bookings().cancelBooking(bookingId);
                    yield Response.ok(requestId, Map.of("booking", toBookingDto(cancelled)));
                }
                case "booking.getByUser" -> {
                    guard.requireRole(currentUserId, RoleName.CLIENT, RoleName.EMPLOYEE, RoleName.ADMIN);
                    Long userId = readLong(data, "userId", true);
                    if (!Objects.equals(currentUserId, userId)) {
                        throw new RuntimeException("Доступ запрещён: недостаточно прав");
                    }
                    List<Booking> bookings = service.bookings().getBookingsByUser(userId);
                    yield Response.ok(requestId, Map.of("bookings", bookings.stream().map(RequestController::toBookingDtoFull).toList()));
                }
                case "booking.confirm" -> {
                    guard.requireRole(currentUserId, RoleName.EMPLOYEE, RoleName.ADMIN);
                    Long bookingId = readLong(data, "bookingId", true);
                    Booking booking = service.bookings().confirmBooking(bookingId);
                    yield Response.ok(requestId, Map.of("booking", toBookingDto(booking)));
                }
                case "booking.reject" -> {
                    guard.requireRole(currentUserId, RoleName.EMPLOYEE, RoleName.ADMIN);
                    Long bookingId = readLong(data, "bookingId", true);
                    Booking booking = service.bookings().rejectBooking(bookingId);
                    yield Response.ok(requestId, Map.of("booking", toBookingDto(booking)));
                }
                case "booking.manage" -> {
                    guard.requireRole(currentUserId, RoleName.ADMIN);
                    Long bookingId = readLong(data, "bookingId", true);
                    BookingStatus status = readEnum(data, "status", BookingStatus.class, true, null);
                    Booking booking = service.bookings().manageBookingStatus(bookingId, status);
                    yield Response.ok(requestId, Map.of("booking", toBookingDto(booking)));
                }
                case "booking.reschedule" -> {
                    guard.requireRole(currentUserId, RoleName.ADMIN);
                    Booking booking = service.bookings().rescheduleBooking(
                            readLong(data, "bookingId", true),
                            readLong(data, "newEventId", true)
                    );
                    yield Response.ok(requestId, Map.of("booking", toBookingDtoFull(booking)));
                }

                // === USER ===
                case "user.get" -> {
                    guard.requireRole(currentUserId, RoleName.CLIENT, RoleName.EMPLOYEE, RoleName.ADMIN);
                    Long targetUserId = readLong(data, "userId", true);
                    if (!Objects.equals(currentUserId, targetUserId)) {
                        throw new RuntimeException("Доступ запрещён: недостаточно прав");
                    }
                    User user = service.users().getUserById(targetUserId);
                    yield Response.ok(requestId, Map.of("user", toUserDto(user)));
                }
                case "user.list" -> {
                    guard.requireRole(currentUserId, RoleName.ADMIN);
                    List<User> users = service.users().getAllUsers();
                    yield Response.ok(requestId, Map.of("users", users.stream().map(RequestController::toUserDto).toList()));
                }
                case "user.create" -> {
                    guard.requireRole(currentUserId, RoleName.ADMIN);
                    User user = service.users().createUser(
                            readString(data, "login", true),
                            readString(data, "password", true),
                            readString(data, "email", true),
                            readString(data, "fullName", true),
                            readString(data, "phone", false),
                            readEnum(data, "role", RoleName.class, true, null),
                            readBoolean(data, "isActive", false, true)
                    );
                    yield Response.ok(requestId, Map.of("user", toUserDto(user)));
                }
                case "user.update" -> {
                    guard.requireRole(currentUserId, RoleName.ADMIN);
                    Long userId = readLong(data, "userId", true);
                    User user = service.users().updateUser(
                            userId,
                            readString(data, "email", false),
                            readString(data, "fullName", false),
                            readString(data, "phone", false),
                            readEnum(data, "role", RoleName.class, false, null),
                            readBooleanObj(data, "isActive")
                    );
                    yield Response.ok(requestId, Map.of("user", toUserDto(user)));
                }
                case "user.delete" -> {
                    guard.requireRole(currentUserId, RoleName.ADMIN);
                    Long userId = readLong(data, "userId", true);
                    service.users().deleteUser(userId);
                    yield Response.ok(requestId, Map.of("deleted", true));
                }

                // === VENUE ===
                case "venue.list" -> {
                    guard.requireRole(currentUserId, RoleName.ADMIN);
                    yield Response.ok(requestId, Map.of("venues", service.venues().getAllVenues().stream().map(RequestController::toVenueDto).toList()));
                }
                case "venue.create" -> {
                    guard.requireRole(currentUserId, RoleName.ADMIN);
                    Venue venue = service.venues().createVenue(
                            readString(data, "name", true),
                            readString(data, "address", true),
                            readInt(data, "capacity", true),
                            readString(data, "description", false)
                    );
                    yield Response.ok(requestId, Map.of("venue", toVenueDto(venue)));
                }
                case "venue.update" -> {
                    guard.requireRole(currentUserId, RoleName.ADMIN);
                    Venue venue = service.venues().updateVenue(
                            readLong(data, "venueId", true),
                            readString(data, "name", false),
                            readString(data, "address", false),
                            readIntObj(data, "capacity"),
                            readString(data, "description", false)
                    );
                    yield Response.ok(requestId, Map.of("venue", toVenueDto(venue)));
                }
                case "venue.delete" -> {
                    guard.requireRole(currentUserId, RoleName.ADMIN);
                    service.venues().deleteVenue(readLong(data, "venueId", true));
                    yield Response.ok(requestId, Map.of("deleted", true));
                }

                // === EMPLOYEE ===
                case "employee.list" -> {
                    guard.requireRole(currentUserId, RoleName.ADMIN);
                    yield Response.ok(requestId, Map.of("employees", service.employees().getAllEmployees().stream().map(RequestController::toEmployeeDto).toList()));
                }
                case "employee.create" -> {
                    guard.requireRole(currentUserId, RoleName.ADMIN);
                    Employee employee = service.employees().createEmployee(
                            readString(data, "fullName", true),
                            readString(data, "position", true),
                            readString(data, "phone", false),
                            readString(data, "email", true)
                    );
                    yield Response.ok(requestId, Map.of("employee", toEmployeeDto(employee)));
                }
                case "employee.update" -> {
                    guard.requireRole(currentUserId, RoleName.ADMIN);
                    Employee employee = service.employees().updateEmployee(
                            readLong(data, "employeeId", true),
                            readString(data, "fullName", false),
                            readString(data, "position", false),
                            readString(data, "phone", false),
                            readString(data, "email", false)
                    );
                    yield Response.ok(requestId, Map.of("employee", toEmployeeDto(employee)));
                }
                case "employee.delete" -> {
                    guard.requireRole(currentUserId, RoleName.ADMIN);
                    service.employees().deleteEmployee(readLong(data, "employeeId", true));
                    yield Response.ok(requestId, Map.of("deleted", true));
                }
                case "employee.linkUser" -> {
                    guard.requireRole(currentUserId, RoleName.ADMIN);
                    Employee employee = service.employees().linkUser(
                            readLong(data, "employeeId", true),
                            readLong(data, "userId", true)
                    );
                    yield Response.ok(requestId, Map.of("employee", toEmployeeDto(employee)));
                }

                // === REVIEW ===
                case "review.list" -> {
                    guard.requireRole(currentUserId, RoleName.EMPLOYEE, RoleName.ADMIN);
                    List<Review> reviews = service.reviews().listAll();
                    yield Response.ok(requestId, Map.of("reviews",
                            reviews.stream().map(RequestController::toReviewDto).toList()));
                }
                case "review.create" -> {
                    guard.requireRole(currentUserId, RoleName.CLIENT, RoleName.EMPLOYEE, RoleName.ADMIN);
                    String comment = readString(data, "comment", false);
                    Review review = comment != null && !comment.isBlank()
                            ? service.reviews().createReview(currentUserId, readLong(data, "eventId", true), readInt(data, "rating", true), comment)
                            : service.reviews().createReview(currentUserId, readLong(data, "eventId", true), readInt(data, "rating", true));
                    yield Response.ok(requestId, Map.of("review", toReviewDto(review)));
                }

                // === REPORT / OPS ===
                case "report.get" -> {
                    guard.requireRole(currentUserId, RoleName.ADMIN);
                    yield Response.ok(requestId, Map.of("report", service.reports().getSummaryReport()));
                }
                case "report.generate" -> {
                    guard.requireRole(currentUserId, RoleName.ADMIN);
                    LocalDate from = LocalDate.parse(readString(data, "from", true));
                    LocalDate to   = LocalDate.parse(readString(data, "to",   true));
                    yield Response.ok(requestId, Map.of("report", service.reports().generateReport(from, to)));
                }
                case "attendance.mark" -> {
                    guard.requireRole(currentUserId, RoleName.EMPLOYEE, RoleName.ADMIN);
                    Booking booking = service.bookings().markAttendance(readLong(data, "bookingId", true));
                    yield Response.ok(requestId, Map.of("booking", toBookingDto(booking)));
                }
                case "schedule.getMy" -> {
                    guard.requireRole(currentUserId, RoleName.EMPLOYEE, RoleName.ADMIN);
                    Long employeeId = readLong(data, "employeeId", true);
                    List<Event> events = service.events().getScheduleForEmployee(employeeId);
                    yield Response.ok(requestId, Map.of("events", events.stream().map(RequestController::toEventDto).toList()));
                }
                case "event.myEvents" -> {
                    guard.requireRole(currentUserId, RoleName.EMPLOYEE, RoleName.ADMIN);
                    List<Event> events = service.events().getEventsForLinkedUser(currentUserId);
                    yield Response.ok(requestId, Map.of("events", events.stream().map(RequestController::toEventDtoFull).toList()));
                }
                case "booking.listByEvent" -> {
                    User currentUser = guard.requireRole(currentUserId, RoleName.EMPLOYEE, RoleName.ADMIN);
                    Long eventId = readLong(data, "eventId", true);
                    RoleName currentRole = currentUser.getRole() != null ? currentUser.getRole().getRoleName() : null;
                    if (currentRole != RoleName.ADMIN) {
                        List<Event> myEvents = service.events().getEventsForLinkedUser(currentUserId);
                        boolean owns = myEvents.stream().anyMatch(e -> Objects.equals(e.getEventId(), eventId));
                        if (!owns) throw new RuntimeException("Доступ запрещён");
                    }
                    List<Booking> bookings = service.bookings().getBookingsByEvent(eventId);
                    yield Response.ok(requestId, Map.of("bookings", bookings.stream().map(RequestController::toBookingDtoFull).toList()));
                }

                default -> Response.error(requestId, "UNKNOWN_ACTION", "Неизвестное действие: " + action);
            };
        } catch (RuntimeException e) {
            String requestId = request != null ? request.getRequestId() : null;
            String message = e.getMessage() != null ? e.getMessage() : "Непредвиденная ошибка";
            return Response.error(requestId, "ERROR", message);
        }
    }

    private static String readString(Map<String, Object> data, String key, boolean required) {
        Object v = data != null ? data.get(key) : null;
        if (v == null) {
            if (required) throw new RuntimeException("Отсутствует поле: " + key);
            return null;
        }
        if (v instanceof String s) {
            if (required && s.isBlank()) throw new RuntimeException("Поле пустое: " + key);
            return s;
        }
        return String.valueOf(v);
    }

    private static Long readLong(Map<String, Object> data, String key, boolean required) {
        Object v = data != null ? data.get(key) : null;
        if (v == null) {
            if (required) throw new RuntimeException("Отсутствует поле: " + key);
            return null;
        }
        if (v instanceof Number n) return n.longValue();
        if (v instanceof String s) {
            try {
                return Long.parseLong(s);
            } catch (NumberFormatException e) {
                throw new RuntimeException("Некорректное число в поле: " + key);
            }
        }
        throw new RuntimeException("Некорректный тип данных в поле: " + key);
    }

    private static int readInt(Map<String, Object> data, String key, boolean required) {
        Object v = data != null ? data.get(key) : null;
        if (v == null) {
            if (required) throw new RuntimeException("Отсутствует поле: " + key);
            return 0;
        }
        if (v instanceof Number n) return n.intValue();
        if (v instanceof String s) {
            try {
                return Integer.parseInt(s);
            } catch (NumberFormatException e) {
                throw new RuntimeException("Некорректное число в поле: " + key);
            }
        }
        throw new RuntimeException("Некорректный тип данных в поле: " + key);
    }

    private static Integer readIntObj(Map<String, Object> data, String key) {
        Object v = data != null ? data.get(key) : null;
        if (v == null) return null;
        if (v instanceof Number n) return n.intValue();
        if (v instanceof String s) {
            try {
                return Integer.parseInt(s);
            } catch (NumberFormatException e) {
                throw new RuntimeException("Некорректное число в поле: " + key);
            }
        }
        throw new RuntimeException("Некорректный тип данных в поле: " + key);
    }

    private static BigDecimal readBigDecimal(Map<String, Object> data, String key, boolean required) {
        Object v = data != null ? data.get(key) : null;
        if (v == null) {
            if (required) throw new RuntimeException("Отсутствует поле: " + key);
            return null;
        }
        try {
            return new BigDecimal(String.valueOf(v));
        } catch (NumberFormatException e) {
            throw new RuntimeException("Некорректное число в поле: " + key);
        }
    }

    private static LocalDateTime readDateTime(Map<String, Object> data, String key, boolean required) {
        String value = readString(data, key, required);
        if (value == null) return null;
        try {
            return LocalDateTime.parse(value);
        } catch (Exception e) {
            throw new RuntimeException("Некорректный формат даты в поле: " + key);
        }
    }

    private static boolean readBoolean(Map<String, Object> data, String key, boolean required, boolean defaultValue) {
        Boolean value = readBooleanObj(data, key);
        if (value == null) {
            if (required) throw new RuntimeException("Отсутствует поле: " + key);
            return defaultValue;
        }
        return value;
    }

    private static Boolean readBooleanObj(Map<String, Object> data, String key) {
        Object v = data != null ? data.get(key) : null;
        if (v == null) return null;
        if (v instanceof Boolean b) return b;
        if (v instanceof String s) return Boolean.parseBoolean(s);
        throw new RuntimeException("Некорректное значение в поле: " + key);
    }

    private static <E extends Enum<E>> E readEnum(Map<String, Object> data, String key, Class<E> enumClass,
                                                  boolean required, E defaultValue) {
        String value = readString(data, key, required);
        if (value == null) return defaultValue;
        try {
            return Enum.valueOf(enumClass, value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new RuntimeException("Недопустимое значение для поля " + key + ": " + value);
        }
    }

    private static Map<String, Object> toUserDto(User user) {
        if (user == null) return null;
        Map<String, Object> m = new HashMap<>();
        m.put("userId", user.getUserId());
        m.put("login", user.getLogin());
        m.put("email", user.getEmail());
        m.put("fullName", user.getFullName());
        m.put("phone", user.getPhone());
        m.put("createdAt", user.getCreatedAt());
        m.put("isActive", user.isActive());
        m.put("isOnline", ru.culturalcenter.network.SessionRegistry.getInstance().isOnline(user.getUserId()));
        m.put("role", user.getRole() != null ? String.valueOf(user.getRole().getRoleName()) : null);
        return m;
    }

    private static Map<String, Object> toEventDtoFull(Event event) {
        if (event == null) return null;
        Map<String, Object> m = new HashMap<>();
        m.put("eventId",          event.getEventId());
        m.put("title",            event.getTitle());
        m.put("type",             event.getType());
        m.put("description",      event.getDescription() != null ? event.getDescription() : "");
        m.put("startDateTime",    event.getStartDateTime());
        m.put("durationMinutes",  event.getDurationMinutes());
        m.put("maxCapacity",      event.getMaxCapacity());
        m.put("currentBookings",  event.getCurrentBookings());
        m.put("price",            event.getPrice());
        m.put("status",           event.getStatus());
        if (event.getVenue() != null) {
            m.put("venueId",   event.getVenue().getVenueId());
            m.put("venueName", event.getVenue().getName());
        }
        if (event.getEmployee() != null) {
            m.put("employeeId",   event.getEmployee().getEmployeeId());
            m.put("employeeName", event.getEmployee().getFullName());
        }
        return m;
    }

    private static Map<String, Object> toEventDto(Event event) {
        if (event == null) return null;
        return Map.of(
                "eventId", event.getEventId(),
                "title", event.getTitle(),
                "type", event.getType(),
                "description", event.getDescription(),
                "startDateTime", event.getStartDateTime(),
                "durationMinutes", event.getDurationMinutes(),
                "maxCapacity", event.getMaxCapacity(),
                "currentBookings", event.getCurrentBookings(),
                "price", event.getPrice(),
                "status", event.getStatus()
        );
    }

    private static Map<String, Object> toBookingDtoFull(Booking booking) {
        if (booking == null) return null;
        Map<String, Object> m = new HashMap<>();
        m.put("bookingId",   booking.getBookingId());
        m.put("userId",      booking.getUser()  != null ? booking.getUser().getUserId()    : null);
        m.put("userLogin",   booking.getUser()  != null ? booking.getUser().getLogin()     : null);
        m.put("eventId",     booking.getEvent() != null ? booking.getEvent().getEventId()  : null);
        m.put("eventTitle",  booking.getEvent() != null ? booking.getEvent().getTitle()    : null);
        m.put("seatsCount",  booking.getSeatsCount());
        m.put("createdAt",   booking.getCreatedAt());
        m.put("status",      booking.getStatus());
        m.put("totalPrice",  booking.getTotalPrice());
        return m;
    }

    private static Map<String, Object> toBookingDto(Booking booking) {
        if (booking == null) return null;
        Map<String, Object> m = new HashMap<>();
        m.put("bookingId", booking.getBookingId());
        m.put("userId", booking.getUser() != null ? booking.getUser().getUserId() : null);
        m.put("eventId", booking.getEvent() != null ? booking.getEvent().getEventId() : null);
        m.put("seatsCount", booking.getSeatsCount());
        m.put("createdAt", booking.getCreatedAt());
        m.put("status", booking.getStatus());
        m.put("totalPrice", booking.getTotalPrice());
        return m;
    }

    private static Map<String, Object> toVenueDto(Venue venue) {
        if (venue == null) return null;
        Map<String, Object> m = new HashMap<>();
        m.put("venueId", venue.getVenueId());
        m.put("name", venue.getName());
        m.put("address", venue.getAddress());
        m.put("capacity", venue.getCapacity());
        m.put("description", venue.getDescription());
        return m;
    }

    private static Map<String, Object> toEmployeeDto(Employee employee) {
        if (employee == null) return null;
        Map<String, Object> m = new HashMap<>();
        m.put("employeeId", employee.getEmployeeId());
        m.put("fullName", employee.getFullName());
        m.put("position", employee.getPosition());
        m.put("phone", employee.getPhone());
        m.put("email", employee.getEmail());
        m.put("linkedUserId", employee.getLinkedUser() != null ? employee.getLinkedUser().getUserId() : null);
        return m;
    }

    private static Map<String, Object> toReviewDto(Review review) {
        if (review == null) return null;
        Map<String, Object> m = new HashMap<>();
        m.put("reviewId",   review.getReviewId());
        m.put("userId",     review.getUser()  != null ? review.getUser().getUserId()   : null);
        m.put("userLogin",  review.getUser()  != null ? review.getUser().getLogin()    : null);
        m.put("eventId",    review.getEvent() != null ? review.getEvent().getEventId() : null);
        m.put("eventTitle", review.getEvent() != null ? review.getEvent().getTitle()   : null);
        m.put("rating",     review.getRating());
        m.put("comment",    review.getComment());
        m.put("createdAt",  review.getCreatedAt());
        return m;
    }
}

