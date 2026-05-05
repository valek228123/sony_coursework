package ru.culturalcenter.client.controller;

import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.util.StringConverter;
import ru.culturalcenter.client.model.Request;
import ru.culturalcenter.client.model.Response;
import ru.culturalcenter.client.network.NetworkClient;
import ru.culturalcenter.client.view.AdminView;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

public final class AdminController {

    private final NetworkClient client;
    private final AdminView view;
    private final Long adminId;

    private List<Map<String, Object>> cachedVenues    = new ArrayList<>();
    private List<Map<String, Object>> cachedEmployees = new ArrayList<>();
    private List<Map<String, Object>> cachedUsers     = new ArrayList<>();
    private List<Map<String, Object>> cachedEvents    = new ArrayList<>();

    public AdminController(NetworkClient client, AdminView view, Map<String, Object> adminUser) {
        this.client  = Objects.requireNonNull(client, "client");
        this.view    = Objects.requireNonNull(view, "view");
        this.adminId = asLong(adminUser.get("userId"));
        bind();
    }

    private void bind() {
        view.refreshEventsBtn().setOnAction(e -> refreshEvents());
        view.createEventBtn().setOnAction(e -> showCreateEventDialog());
        view.editEventBtn().setOnAction(e -> showEditEventDialog());
        view.deleteEventBtn().setOnAction(e ->
                deleteSelected(view.eventsTable(), "eventId", "event.delete", this::refreshEvents));

        view.refreshUsersBtn().setOnAction(e -> refreshUsers());
        view.createUserBtn().setOnAction(e -> showCreateUserDialog());
        view.editUserBtn().setOnAction(e -> showEditUserDialog());
        view.deleteUserBtn().setOnAction(e ->
                deleteSelected(view.usersTable(), "userId", "user.delete", this::refreshUsers));

        view.refreshVenuesBtn().setOnAction(e -> refreshVenues());
        view.createVenueBtn().setOnAction(e -> showCreateVenueDialog());
        view.editVenueBtn().setOnAction(e -> showEditVenueDialog());
        view.deleteVenueBtn().setOnAction(e ->
                deleteSelected(view.venuesTable(), "venueId", "venue.delete", this::refreshVenues));

        view.refreshEmployeesBtn().setOnAction(e -> refreshEmployees());
        view.createEmployeeBtn().setOnAction(e -> showCreateEmployeeDialog());
        view.editEmployeeBtn().setOnAction(e -> showEditEmployeeDialog());
        view.deleteEmployeeBtn().setOnAction(e ->
                deleteSelected(view.employeesTable(), "employeeId", "employee.delete", this::refreshEmployees));
        view.linkUserBtn().setOnAction(e -> showLinkUserDialog());

        view.refreshBookingsBtn().setOnAction(e -> refreshBookings());
        view.confirmBookingBtn().setOnAction(e -> confirmBooking());
        view.rejectBookingBtn().setOnAction(e -> rejectBooking());
        view.rescheduleBookingBtn().setOnAction(e -> rescheduleBooking());
        view.cancelBookingBtn().setOnAction(e -> cancelBooking());

        view.loadReportBtn().setOnAction(e -> loadReport());

        view.refreshReviewsBtn().setOnAction(e -> refreshReviews());
        view.viewReviewBtn().setOnAction(e -> showReviewDetail(
                view.reviewsTable().getSelectionModel().getSelectedItem()));
        view.reviewsTable().setOnMouseClicked(e -> {
            if (e.getClickCount() == 2)
                showReviewDetail(view.reviewsTable().getSelectionModel().getSelectedItem());
        });

        view.tabPane().getSelectionModel().selectedItemProperty().addListener((obs, oldTab, newTab) -> {
            if (newTab != null && "Бронирования".equals(newTab.getText())) {
                refreshBookings();
            }
            if (newTab != null && "Отзывы".equals(newTab.getText())) {
                refreshReviews();
            }
        });
    }

    // ── Events ───────────────────────────────────────────────────────────────

    public void refreshEvents() {
        view.refreshEventsBtn().setDisable(true);
        runAsync(() -> {
            List<Map<String, Object>> events    = fetchList("event.list",    Map.of(), "events");
            List<Map<String, Object>> venues    = fetchList("venue.list",    Map.of(), "venues");
            List<Map<String, Object>> employees = fetchList("employee.list", Map.of(), "employees");
            return new Object[]{events, venues, employees};
        }, result -> {
            view.refreshEventsBtn().setDisable(false);
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> events = (List<Map<String, Object>>) result[0];
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> venues = (List<Map<String, Object>>) result[1];
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> employees = (List<Map<String, Object>>) result[2];
            cachedEvents    = events;
            view.eventsTable().getItems().setAll(events);
            cachedVenues    = venues;
            cachedEmployees = employees;
        }, "Ошибка загрузки мероприятий",
           () -> view.refreshEventsBtn().setDisable(false));
    }

    private void showCreateEventDialog() {
        if (cachedVenues.isEmpty()) {
            showError("Данные не загружены", "Сначала нажмите «Обновить» на вкладке Мероприятия");
            return;
        }
        eventForm("Создать мероприятие", Map.of()).ifPresent(data ->
                runAsync(() -> {
                    Response r = client.sendRequest(Request.of(adminId, "event.create", data));
                    if (!r.isOk()) throw new RuntimeException(r.getError());
                    return null;
                }, unused -> refreshEvents(), "Ошибка создания мероприятия")
        );
    }

    private void showEditEventDialog() {
        Map<String, Object> sel = view.eventsTable().getSelectionModel().getSelectedItem();
        if (sel == null) { showError("Изменение", "Выберите мероприятие"); return; }
        eventForm("Изменить мероприятие", sel).ifPresent(data -> {
            data.put("eventId", asLong(sel.get("eventId")));
            runAsync(() -> {
                Response r = client.sendRequest(Request.of(adminId, "event.update", data));
                if (!r.isOk()) throw new RuntimeException(r.getError());
                return null;
            }, unused -> refreshEvents(), "Ошибка изменения мероприятия");
        });
    }

    // ── Users ────────────────────────────────────────────────────────────────

    public void refreshUsers() {
        view.refreshUsersBtn().setDisable(true);
        runAsync(() -> fetchList("user.list", Map.of(), "users"),
                users -> {
                    view.refreshUsersBtn().setDisable(false);
                    cachedUsers = users;
                    view.usersTable().getItems().setAll(users);
                }, "Ошибка загрузки пользователей",
                () -> view.refreshUsersBtn().setDisable(false));
    }

    private void showCreateUserDialog() {
        userCreateForm().ifPresent(data ->
                runAsync(() -> {
                    Response r = client.sendRequest(Request.of(adminId, "user.create", data));
                    if (!r.isOk()) throw new RuntimeException(r.getError());
                    return null;
                }, unused -> refreshUsers(), "Ошибка создания пользователя")
        );
    }

    private void showEditUserDialog() {
        Map<String, Object> sel = view.usersTable().getSelectionModel().getSelectedItem();
        if (sel == null) { showError("Изменение", "Выберите пользователя"); return; }
        userEditForm(sel).ifPresent(data -> {
            data.put("userId", asLong(sel.get("userId")));
            runAsync(() -> {
                Response r = client.sendRequest(Request.of(adminId, "user.update", data));
                if (!r.isOk()) throw new RuntimeException(r.getError());
                return null;
            }, unused -> refreshUsers(), "Ошибка изменения пользователя");
        });
    }

    // ── Venues ───────────────────────────────────────────────────────────────

    public void refreshVenues() {
        view.refreshVenuesBtn().setDisable(true);
        runAsync(() -> fetchList("venue.list", Map.of(), "venues"),
                venues -> {
                    view.refreshVenuesBtn().setDisable(false);
                    view.venuesTable().getItems().setAll(venues);
                }, "Ошибка загрузки площадок",
                () -> view.refreshVenuesBtn().setDisable(false));
    }

    private void showCreateVenueDialog() {
        venueForm("Создать площадку", Map.of()).ifPresent(data ->
                runAsync(() -> {
                    Response r = client.sendRequest(Request.of(adminId, "venue.create", data));
                    if (!r.isOk()) throw new RuntimeException(r.getError());
                    return null;
                }, unused -> refreshVenues(), "Ошибка создания площадки")
        );
    }

    private void showEditVenueDialog() {
        Map<String, Object> sel = view.venuesTable().getSelectionModel().getSelectedItem();
        if (sel == null) { showError("Изменение", "Выберите площадку"); return; }
        venueForm("Изменить площадку", sel).ifPresent(data -> {
            data.put("venueId", asLong(sel.get("venueId")));
            runAsync(() -> {
                Response r = client.sendRequest(Request.of(adminId, "venue.update", data));
                if (!r.isOk()) throw new RuntimeException(r.getError());
                return null;
            }, unused -> refreshVenues(), "Ошибка изменения площадки");
        });
    }

    // ── Employees ────────────────────────────────────────────────────────────

    public void refreshEmployees() {
        view.refreshEmployeesBtn().setDisable(true);
        runAsync(() -> fetchList("employee.list", Map.of(), "employees"),
                employees -> {
                    view.refreshEmployeesBtn().setDisable(false);
                    cachedEmployees = employees;
                    view.employeesTable().getItems().setAll(employees);
                }, "Ошибка загрузки сотрудников",
                () -> view.refreshEmployeesBtn().setDisable(false));
    }

    private void showCreateEmployeeDialog() {
        employeeForm("Создать сотрудника", Map.of()).ifPresent(data ->
                runAsync(() -> {
                    Response r = client.sendRequest(Request.of(adminId, "employee.create", data));
                    if (!r.isOk()) throw new RuntimeException(r.getError());
                    return null;
                }, unused -> refreshEmployees(), "Ошибка создания сотрудника")
        );
    }

    private void showEditEmployeeDialog() {
        Map<String, Object> sel = view.employeesTable().getSelectionModel().getSelectedItem();
        if (sel == null) { showError("Изменение", "Выберите сотрудника"); return; }
        employeeForm("Изменить сотрудника", sel).ifPresent(data -> {
            data.put("employeeId", asLong(sel.get("employeeId")));
            runAsync(() -> {
                Response r = client.sendRequest(Request.of(adminId, "employee.update", data));
                if (!r.isOk()) throw new RuntimeException(r.getError());
                return null;
            }, unused -> refreshEmployees(), "Ошибка изменения сотрудника");
        });
    }

    private void showLinkUserDialog() {
        if (cachedUsers.isEmpty()) {
            showError("Данные не загружены", "Сначала откройте вкладку «Пользователи» и нажмите «Обновить»");
            return;
        }

        if (cachedUsers.isEmpty()) {
            showError("Нет пользователей", "Список пользователей пуст");
            return;
        }

        GridPane grid = grid();

        ComboBox<Map<String, Object>> employeeBox = new ComboBox<>();
        employeeBox.getItems().addAll(cachedEmployees);
        employeeBox.setConverter(mapConverter("employeeId", "fullName"));
        Map<String, Object> selectedEmployee = view.employeesTable().getSelectionModel().getSelectedItem();
        if (selectedEmployee != null) {
            Long selId = asLong(selectedEmployee.get("employeeId"));
            cachedEmployees.stream()
                    .filter(e -> Objects.equals(asLong(e.get("employeeId")), selId))
                    .findFirst().ifPresent(employeeBox::setValue);
        }

        ComboBox<Map<String, Object>> userBox = new ComboBox<>();
        userBox.getItems().addAll(cachedUsers);
        userBox.setConverter(mapConverter("userId", "login"));

        int row = 0;
        grid.addRow(row++, new Label("Сотрудник *"), employeeBox);
        grid.addRow(row,   new Label("Пользователь *"), userBox);

        makeDialog("Привязать пользователя", grid, () -> {
            Map<String, Object> data = new HashMap<>();
            if (employeeBox.getValue() != null)
                data.put("employeeId", asLong(employeeBox.getValue().get("employeeId")));
            if (userBox.getValue() != null)
                data.put("userId", asLong(userBox.getValue().get("userId")));
            return data;
        }).showAndWait().ifPresent(data -> {
            if (data.get("employeeId") == null) { showError("Ошибка", "Выберите сотрудника"); return; }
            if (data.get("userId") == null)      { showError("Ошибка", "Выберите пользователя"); return; }
            runAsync(() -> {
                Response r = client.sendRequest(Request.of(adminId, "employee.linkUser", data));
                if (!r.isOk()) throw new RuntimeException(r.getError());
                return null;
            }, unused -> refreshEmployees(), "Ошибка привязки пользователя");
        });
    }

    // ── Bookings ─────────────────────────────────────────────────────────────

    public void refreshBookings() {
        view.refreshBookingsBtn().setDisable(true);
        runAsync(() -> fetchList("booking.list", Map.of(), "bookings"),
                bookings -> {
                    view.refreshBookingsBtn().setDisable(false);
                    view.bookingsTable().getItems().setAll(bookings);
                }, "Ошибка загрузки бронирований",
                () -> view.refreshBookingsBtn().setDisable(false));
    }

    private void confirmBooking() {
        Map<String, Object> sel = view.bookingsTable().getSelectionModel().getSelectedItem();
        if (sel == null) { showError("Подтверждение", "Выберите бронирование"); return; }
        Map<String, Object> payload = Map.of("bookingId", asLong(sel.get("bookingId")));
        runAsync(() -> {
            Response r = client.sendRequest(Request.of(adminId, "booking.confirm", payload));
            if (!r.isOk()) throw new RuntimeException(r.getError());
            return null;
        }, unused -> refreshBookings(), "Ошибка подтверждения бронирования");
    }

    private void rejectBooking() {
        Map<String, Object> sel = view.bookingsTable().getSelectionModel().getSelectedItem();
        if (sel == null) { showError("Отклонение", "Выберите бронирование"); return; }
        Map<String, Object> payload = Map.of("bookingId", asLong(sel.get("bookingId")));
        runAsync(() -> {
            Response r = client.sendRequest(Request.of(adminId, "booking.reject", payload));
            if (!r.isOk()) throw new RuntimeException(r.getError());
            return null;
        }, unused -> refreshBookings(), "Ошибка отклонения бронирования");
    }

    private void cancelBooking() {
        Map<String, Object> sel = view.bookingsTable().getSelectionModel().getSelectedItem();
        if (sel == null) { showError("Отмена", "Выберите бронирование"); return; }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Отменить выбранное бронирование?", ButtonType.YES, ButtonType.CANCEL);
        confirm.setHeaderText(null);
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.YES) return;

        Map<String, Object> payload = new HashMap<>();
        payload.put("bookingId", asLong(sel.get("bookingId")));
        payload.put("status", "CANCELLED");
        runAsync(() -> {
            Response r = client.sendRequest(Request.of(adminId, "booking.manage", payload));
            if (!r.isOk()) throw new RuntimeException(r.getError());
            return null;
        }, unused -> refreshBookings(), "Ошибка отмены бронирования");
    }

    private void rescheduleBooking() {
        Map<String, Object> sel = view.bookingsTable().getSelectionModel().getSelectedItem();
        if (sel == null) { showError("Перенос", "Выберите бронирование"); return; }

        if (cachedEvents.isEmpty()) {
            showError("Данные не загружены", "Сначала откройте вкладку «Мероприятия» и нажмите «Обновить»");
            return;
        }

        List<Map<String, Object>> activeEvents = cachedEvents.stream()
                .filter(e -> "ACTIVE".equals(str(e, "status", "")))
                .toList();

        if (activeEvents.isEmpty()) {
            showError("Нет активных мероприятий", "Нет активных мероприятий для переноса");
            return;
        }

        GridPane grid = grid();
        ComboBox<Map<String, Object>> eventBox = new ComboBox<>();
        eventBox.getItems().addAll(activeEvents);
        eventBox.setConverter(mapConverter("eventId", "title"));
        grid.addRow(0, new Label("Новое мероприятие *"), eventBox);

        makeDialog("Перенести бронирование", grid, () -> {
            Map<String, Object> data = new HashMap<>();
            data.put("bookingId", asLong(sel.get("bookingId")));
            if (eventBox.getValue() != null)
                data.put("newEventId", asLong(eventBox.getValue().get("eventId")));
            return data;
        }).showAndWait().ifPresent(data -> {
            if (data.get("newEventId") == null) { showError("Ошибка", "Выберите мероприятие"); return; }
            runAsync(() -> {
                Response r = client.sendRequest(Request.of(adminId, "booking.reschedule", data));
                if (!r.isOk()) throw new RuntimeException(r.getError());
                return null;
            }, unused -> refreshBookings(), "Ошибка переноса бронирования");
        });
    }

    // ── Reviews ──────────────────────────────────────────────────────────────

    public void refreshReviews() {
        view.refreshReviewsBtn().setDisable(true);
        runAsync(() -> fetchList("review.list", Map.of(), "reviews"),
                reviews -> {
                    view.refreshReviewsBtn().setDisable(false);
                    view.reviewsTable().getItems().setAll(reviews);
                }, "Ошибка загрузки отзывов",
                () -> view.refreshReviewsBtn().setDisable(false));
    }

    private static void showReviewDetail(Map<String, Object> review) {
        if (review == null) return;

        String user  = String.valueOf(review.getOrDefault("userLogin",  "—"));
        String event = String.valueOf(review.getOrDefault("eventTitle", "—"));
        String date  = String.valueOf(review.getOrDefault("createdAt",  "—"));
        Object rObj  = review.get("rating");
        int rating   = rObj instanceof Number n ? n.intValue() : 0;
        String stars = "★".repeat(rating) + "☆".repeat(5 - rating);
        Object commentObj = review.get("comment");
        String comment = (commentObj != null && !String.valueOf(commentObj).isBlank()
                && !"null".equals(String.valueOf(commentObj)))
                ? String.valueOf(commentObj)
                : "Пользователь не оставил комментарий";

        javafx.scene.layout.VBox box = new javafx.scene.layout.VBox(10);
        box.setPadding(new Insets(16));
        box.setPrefWidth(400);

        javafx.scene.control.Label lUser  = new javafx.scene.control.Label("Пользователь: " + user);
        javafx.scene.control.Label lEvent = new javafx.scene.control.Label("Мероприятие: " + event);
        javafx.scene.control.Label lDate  = new javafx.scene.control.Label("Дата: " + date);
        javafx.scene.control.Label lStars = new javafx.scene.control.Label("Оценка: " + stars + " (" + rating + "/5)");
        lStars.setStyle("-fx-font-size: 16px;");

        javafx.scene.control.TextArea commentArea = new javafx.scene.control.TextArea(comment);
        commentArea.setEditable(false);
        commentArea.setWrapText(true);
        commentArea.setPrefRowCount(4);

        box.getChildren().addAll(lUser, lEvent, lDate, lStars,
                new javafx.scene.control.Label("Комментарий:"), commentArea);

        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Отзыв #" + review.getOrDefault("reviewId", ""));
        dialog.getDialogPane().setContent(box);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.setResizable(true);
        dialog.showAndWait();
    }

    // ── Report ───────────────────────────────────────────────────────────────

    private void loadReport() {
        java.time.LocalDate from = view.reportFromPicker().getValue();
        java.time.LocalDate to   = view.reportToPicker().getValue();
        if (from == null || to == null) {
            showError("Отчёт", "Укажите обе даты периода");
            return;
        }
        if (from.isAfter(to)) {
            showError("Отчёт", "Дата «С» не может быть позже даты «По»");
            return;
        }

        view.loadReportBtn().setDisable(true);
        view.reportArea().setText("Формирование отчёта…");

        Map<String, Object> payload = new HashMap<>();
        payload.put("from", from.toString());
        payload.put("to",   to.toString());

        runAsync(() -> {
            Response r = client.sendRequest(Request.of(adminId, "report.generate", payload));
            if (!r.isOk()) throw new RuntimeException(r.getError());
            return r.getData() != null ? r.getData().get("report") : null;
        }, reportObj -> {
            view.loadReportBtn().setDisable(false);
            if (reportObj instanceof Map<?, ?> m) {
                view.reportArea().setText(formatReport(m, from, to));
            } else {
                view.reportArea().setText("Нет данных за выбранный период");
            }
        }, "Ошибка формирования отчёта",
           () -> view.loadReportBtn().setDisable(false));
    }

    @SuppressWarnings("unchecked")
    private static String formatReport(Map<?, ?> data,
                                       java.time.LocalDate from,
                                       java.time.LocalDate to) {
        java.time.format.DateTimeFormatter fmt =
                java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy");
        StringBuilder sb = new StringBuilder();
        sb.append("=== Отчёт за ").append(from.format(fmt))
          .append(" – ").append(to.format(fmt)).append(" ===\n\n");

        // REVENUE
        Object totalRevenue = data.get("totalRevenue");
        sb.append("ВЫРУЧКА\n");
        sb.append("Всего: ").append(formatMoney(totalRevenue)).append(" руб.\n");
        Object topEventsObj = data.get("topEvents");
        if (topEventsObj instanceof List<?> topList && !topList.isEmpty()) {
            sb.append("Топ мероприятий:\n");
            int idx = 1;
            for (Object item : topList) {
                if (item instanceof Map<?, ?> ev) {
                    Object t = ev.get("title");
                    sb.append("  ").append(idx++).append(". ")
                      .append(t != null ? t : "—")
                      .append(" — ").append(formatMoney(ev.get("revenue"))).append(" руб.\n");
                }
            }
        } else {
            sb.append("Топ мероприятий: нет данных\n");
        }
        sb.append("\n");

        // VENUE STATS
        sb.append("ЗАГРУЖЕННОСТЬ ПЛОЩАДОК\n");
        Object venueObj = data.get("venueStats");
        if (venueObj instanceof List<?> venues && !venues.isEmpty()) {
            for (Object item : venues) {
                if (item instanceof Map<?, ?> v) {
                    Object vname = v.get("venueName");
                    sb.append(vname != null ? vname : "—")
                      .append(": ").append(toInt(v.get("eventCount")))
                      .append(" мероприятий, ")
                      .append(toInt(v.get("totalSeats")))
                      .append(" мест забронировано\n");
                }
            }
        } else {
            sb.append("Нет мероприятий в периоде\n");
        }
        sb.append("\n");

        // REVIEWS
        sb.append("ОТЗЫВЫ\n");
        Object reviewObj = data.get("reviewStats");
        if (reviewObj instanceof Map<?, ?> rs) {
            int count = toInt(rs.get("count"));
            Object avg = rs.get("avgRating");
            sb.append("Всего отзывов: ").append(count);
            if (avg != null) sb.append(", средний рейтинг: ").append(avg);
            sb.append("\n");
            Object distObj = rs.get("distribution");
            if (distObj instanceof Map<?, ?> dist) {
                sb.append("Распределение: ");
                for (int star = 1; star <= 5; star++) {
                    if (star > 1) sb.append(", ");
                    Object val = dist.get(star);
                    if (val == null) val = dist.get(String.valueOf(star));
                    sb.append(star).append("★ — ").append(toInt(val));
                }
                sb.append("\n");
            }
        } else {
            sb.append("Нет данных\n");
        }

        return sb.toString();
    }

    private static String formatMoney(Object v) {
        if (v == null) return "0,00";
        try {
            java.math.BigDecimal bd = new java.math.BigDecimal(String.valueOf(v));
            return String.format("%,.2f", bd).replace(',', ' ').replace('.', ',');
        } catch (NumberFormatException e) {
            return String.valueOf(v);
        }
    }

    private static int toInt(Object v) {
        if (v == null) return 0;
        if (v instanceof Number n) return n.intValue();
        try { return Integer.parseInt(String.valueOf(v)); } catch (NumberFormatException e) { return 0; }
    }

    // ── Generic delete ────────────────────────────────────────────────────────

    private void deleteSelected(TableView<Map<String, Object>> table, String idKey,
                                String action, Runnable onSuccess) {
        Map<String, Object> sel = table.getSelectionModel().getSelectedItem();
        if (sel == null) { showError("Удаление", "Выберите строку"); return; }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Удалить выбранную запись?", ButtonType.YES, ButtonType.CANCEL);
        confirm.setHeaderText(null);
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.YES) return;

        Map<String, Object> payload = new HashMap<>();
        payload.put(idKey, asLong(sel.get(idKey)));

        runAsync(() -> {
            Response r = client.sendRequest(Request.of(adminId, action, payload));
            if (!r.isOk()) throw new RuntimeException(r.getError());
            return null;
        }, unused -> onSuccess.run(), "Ошибка удаления");
    }

    // ── Form dialogs ──────────────────────────────────────────────────────────

    private Optional<Map<String, Object>> eventForm(String title, Map<String, Object> initial) {
        GridPane grid = grid();

        TextField titleFld  = field(initial, "title");
        TextField typeFld   = field(initial, "type");
        TextField descFld   = field(initial, "description");
        TextField startFld  = field(initial, "startDateTime");
        startFld.setPromptText("2025-12-01T18:00:00");
        TextField durFld    = field(initial, "durationMinutes");
        TextField maxCapFld = field(initial, "maxCapacity");
        TextField priceFld  = field(initial, "price");

        ComboBox<String> statusBox = new ComboBox<>();
        statusBox.getItems().addAll("ACTIVE", "CANCELLED", "COMPLETED");
        statusBox.setValue(str(initial, "status", "ACTIVE"));

        ComboBox<Map<String, Object>> venueBox = new ComboBox<>();
        venueBox.getItems().addAll(cachedVenues);
        venueBox.setConverter(mapConverter("venueId", "name"));
        if (initial.containsKey("venueId")) {
            Long vid = asLong(initial.get("venueId"));
            cachedVenues.stream()
                    .filter(v -> Objects.equals(asLong(v.get("venueId")), vid))
                    .findFirst().ifPresent(venueBox::setValue);
        }

        ComboBox<Map<String, Object>> empBox = new ComboBox<>();
        empBox.getItems().addAll(cachedEmployees);
        empBox.setConverter(mapConverter("employeeId", "fullName"));
        if (initial.containsKey("employeeId")) {
            Long eid = asLong(initial.get("employeeId"));
            cachedEmployees.stream()
                    .filter(e -> Objects.equals(asLong(e.get("employeeId")), eid))
                    .findFirst().ifPresent(empBox::setValue);
        }

        int row = 0;
        grid.addRow(row++, new Label("Название *"),   titleFld);
        grid.addRow(row++, new Label("Тип *"),        typeFld);
        grid.addRow(row++, new Label("Описание"),     descFld);
        grid.addRow(row++, new Label("Начало *"),     startFld);
        grid.addRow(row++, new Label("Длит.(мин) *"), durFld);
        grid.addRow(row++, new Label("Макс.мест *"),  maxCapFld);
        grid.addRow(row++, new Label("Цена *"),       priceFld);
        grid.addRow(row++, new Label("Статус"),       statusBox);
        grid.addRow(row++, new Label("Площадка *"),   venueBox);
        grid.addRow(row++, new Label("Сотрудник *"),  empBox);

        return makeDialog(title, grid, () -> {
            Map<String, Object> data = new HashMap<>();
            data.put("title",          titleFld.getText().trim());
            data.put("type",           typeFld.getText().trim());
            data.put("description",    descFld.getText().trim());
            data.put("startDateTime",  startFld.getText().trim());
            data.put("durationMinutes", parseIntSafe(durFld.getText()));
            data.put("maxCapacity",    parseIntSafe(maxCapFld.getText()));
            data.put("price",          priceFld.getText().trim());
            data.put("status",         statusBox.getValue() != null ? statusBox.getValue() : "ACTIVE");
            if (venueBox.getValue() != null)
                data.put("venueId",    asLong(venueBox.getValue().get("venueId")));
            if (empBox.getValue() != null)
                data.put("employeeId", asLong(empBox.getValue().get("employeeId")));
            return data;
        }).showAndWait();
    }

    private Optional<Map<String, Object>> userCreateForm() {
        GridPane grid = grid();

        TextField loginFld   = new TextField();
        PasswordField pwdFld = new PasswordField();
        TextField emailFld   = new TextField();
        TextField nameFld    = new TextField();
        TextField phoneFld   = new TextField();

        ComboBox<String> roleBox = new ComboBox<>();
        roleBox.getItems().addAll("CLIENT", "EMPLOYEE", "ADMIN");
        roleBox.setValue("CLIENT");
        roleBox.setConverter(roleConverter());

        CheckBox activeCb = new CheckBox("Активен");
        activeCb.setSelected(true);

        int row = 0;
        grid.addRow(row++, new Label("Логин *"),  loginFld);
        grid.addRow(row++, new Label("Пароль *"), pwdFld);
        grid.addRow(row++, new Label("Email *"),  emailFld);
        grid.addRow(row++, new Label("Имя *"),    nameFld);
        grid.addRow(row++, new Label("Телефон"),  phoneFld);
        grid.addRow(row++, new Label("Роль *"),   roleBox);
        grid.add(activeCb, 1, row);

        return makeDialog("Создать пользователя", grid, () -> {
            Map<String, Object> data = new HashMap<>();
            data.put("login",    loginFld.getText().trim());
            data.put("password", pwdFld.getText());
            data.put("email",    emailFld.getText().trim());
            data.put("fullName", nameFld.getText().trim());
            data.put("phone",    phoneFld.getText().trim());
            data.put("role",     roleBox.getValue());
            data.put("isActive", activeCb.isSelected());
            return data;
        }).showAndWait();
    }

    private Optional<Map<String, Object>> userEditForm(Map<String, Object> initial) {
        GridPane grid = grid();

        TextField emailFld = field(initial, "email");
        TextField nameFld  = field(initial, "fullName");
        TextField phoneFld = field(initial, "phone");

        ComboBox<String> roleBox = new ComboBox<>();
        roleBox.getItems().addAll("CLIENT", "EMPLOYEE", "ADMIN");
        roleBox.setValue(str(initial, "role", "CLIENT"));
        roleBox.setConverter(roleConverter());

        Object activeVal = initial.get("isActive");
        boolean active = activeVal instanceof Boolean b ? b : !"false".equalsIgnoreCase(String.valueOf(activeVal));
        CheckBox activeCb = new CheckBox("Активен");
        activeCb.setSelected(active);

        int row = 0;
        grid.addRow(row++, new Label("Email"),   emailFld);
        grid.addRow(row++, new Label("Имя"),     nameFld);
        grid.addRow(row++, new Label("Телефон"), phoneFld);
        grid.addRow(row++, new Label("Роль"),    roleBox);
        grid.add(activeCb, 1, row);

        return makeDialog("Изменить пользователя", grid, () -> {
            Map<String, Object> data = new HashMap<>();
            data.put("email",    emailFld.getText().trim());
            data.put("fullName", nameFld.getText().trim());
            data.put("phone",    phoneFld.getText().trim());
            data.put("role",     roleBox.getValue());
            data.put("isActive", activeCb.isSelected());
            return data;
        }).showAndWait();
    }

    private Optional<Map<String, Object>> venueForm(String title, Map<String, Object> initial) {
        GridPane grid = grid();

        TextField nameFld     = field(initial, "name");
        TextField addressFld  = field(initial, "address");
        TextField capacityFld = field(initial, "capacity");
        TextField descFld     = field(initial, "description");

        int row = 0;
        grid.addRow(row++, new Label("Название *"),    nameFld);
        grid.addRow(row++, new Label("Адрес *"),       addressFld);
        grid.addRow(row++, new Label("Вместимость *"), capacityFld);
        grid.addRow(row++, new Label("Описание"),      descFld);

        return makeDialog(title, grid, () -> {
            Map<String, Object> data = new HashMap<>();
            data.put("name",        nameFld.getText().trim());
            data.put("address",     addressFld.getText().trim());
            data.put("capacity",    parseIntSafe(capacityFld.getText()));
            data.put("description", descFld.getText().trim());
            return data;
        }).showAndWait();
    }

    private Optional<Map<String, Object>> employeeForm(String title, Map<String, Object> initial) {
        GridPane grid = grid();

        TextField nameFld     = field(initial, "fullName");
        TextField positionFld = field(initial, "position");
        TextField phoneFld    = field(initial, "phone");
        TextField emailFld    = field(initial, "email");

        int row = 0;
        grid.addRow(row++, new Label("Имя *"),       nameFld);
        grid.addRow(row++, new Label("Должность *"), positionFld);
        grid.addRow(row++, new Label("Телефон"),     phoneFld);
        grid.addRow(row++, new Label("Email *"),     emailFld);

        return makeDialog(title, grid, () -> {
            Map<String, Object> data = new HashMap<>();
            data.put("fullName",  nameFld.getText().trim());
            data.put("position",  positionFld.getText().trim());
            data.put("phone",     phoneFld.getText().trim());
            data.put("email",     emailFld.getText().trim());
            return data;
        }).showAndWait();
    }

    // ── Async helper ──────────────────────────────────────────────────────────

    private <T> void runAsync(Callable<T> work, Consumer<T> onSuccess, String errorTitle) {
        runAsync(work, onSuccess, errorTitle, null);
    }

    private <T> void runAsync(Callable<T> work, Consumer<T> onSuccess, String errorTitle, Runnable onError) {
        Task<T> task = new Task<>() {
            @Override
            protected T call() throws Exception {
                return work.call();
            }
        };
        task.setOnSucceeded(e -> onSuccess.accept(task.getValue()));
        task.setOnFailed(e -> {
            if (onError != null) onError.run();
            Throwable ex = task.getException();
            showError(errorTitle, ex != null ? ex.getMessage() : "Неизвестная ошибка");
        });
        Thread t = new Thread(task);
        t.setDaemon(true);
        t.start();
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> fetchList(String action, Map<String, Object> payload, String key) throws IOException {
        Response resp = client.sendRequest(Request.of(adminId, action, payload));
        if (!resp.isOk())
            throw new RuntimeException(resp.getError() != null ? resp.getError() : "Ошибка: " + action);
        Object obj = resp.getData() != null ? resp.getData().get(key) : null;
        if (obj instanceof List<?> list) return (List<Map<String, Object>>) list;
        return List.of();
    }

    // ── UI helpers ────────────────────────────────────────────────────────────

    private static Dialog<Map<String, Object>> makeDialog(String title, GridPane form,
                                                           java.util.function.Supplier<Map<String, Object>> extractor) {
        Dialog<Map<String, Object>> dialog = new Dialog<>();
        dialog.setTitle(title);
        dialog.setResizable(true);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.getDialogPane().setContent(form);
        dialog.setResultConverter(btn -> btn == ButtonType.OK ? extractor.get() : null);
        return dialog;
    }

    private static StringConverter<String> roleConverter() {
        return new StringConverter<>() {
            @Override public String toString(String s) {
                if (s == null) return "";
                return switch (s) {
                    case "CLIENT"   -> "Клиент";
                    case "EMPLOYEE" -> "Сотрудник";
                    case "ADMIN"    -> "Администратор";
                    default         -> s;
                };
            }
            @Override public String fromString(String s) { return s; }
        };
    }

    private static StringConverter<Map<String, Object>> mapConverter(String idKey, String nameKey) {
        return new StringConverter<>() {
            @Override
            public String toString(Map<String, Object> m) {
                if (m == null) return "";
                return m.getOrDefault(nameKey, "") + " (#" + m.getOrDefault(idKey, "") + ")";
            }
            @Override
            public Map<String, Object> fromString(String s) { return null; }
        };
    }

    private static GridPane grid() {
        GridPane g = new GridPane();
        g.setHgap(10);
        g.setVgap(8);
        g.setPadding(new Insets(16));
        return g;
    }

    private static TextField field(Map<String, Object> m, String key) {
        Object v = m != null ? m.get(key) : null;
        return new TextField(v != null ? String.valueOf(v) : "");
    }

    private static void showError(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR);
        a.setTitle(title);
        a.setHeaderText(null);
        a.setContentText(msg != null ? msg : "Неизвестная ошибка");
        a.showAndWait();
    }

    private static Long asLong(Object v) {
        if (v == null) return null;
        if (v instanceof Number n) return n.longValue();
        try { return Long.parseLong(String.valueOf(v)); }
        catch (NumberFormatException ignored) { return null; }
    }

    private static String str(Map<String, Object> m, String key, String def) {
        if (m == null) return def;
        Object v = m.get(key);
        return v != null ? String.valueOf(v) : def;
    }

    private static int parseIntSafe(String s) {
        if (s == null || s.isBlank()) return 0;
        try { return Integer.parseInt(s.trim()); }
        catch (NumberFormatException ignored) { return 0; }
    }
}