package ru.culturalcenter.client.controller;

import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.util.StringConverter;
import ru.culturalcenter.client.model.Request;
import ru.culturalcenter.client.model.Response;
import ru.culturalcenter.client.network.NetworkClient;
import ru.culturalcenter.client.view.EventsView;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

public final class EventController {
    private final NetworkClient client;
    private final EventsView view;
    private final Map<String, Object> currentUser;

    private List<Map<String, Object>> allEvents = new ArrayList<>();

    public EventController(NetworkClient client, EventsView view, Map<String, Object> currentUser) {
        this.client = Objects.requireNonNull(client, "client");
        this.view = Objects.requireNonNull(view, "view");
        this.currentUser = Objects.requireNonNull(currentUser, "currentUser");
        bind();
    }

    // ── Binding ───────────────────────────────────────────────────────────────

    private void bind() {
        view.refreshButton().setOnAction(e -> refresh());
        view.bookButton().setOnAction(e -> createBooking());

        // filters — re-apply on any change
        view.fromDatePicker().valueProperty().addListener((o, old, v) -> applyFilters());
        view.toDatePicker().valueProperty().addListener((o, old, v) -> applyFilters());
        view.maxPriceField().textProperty().addListener((o, old, v) -> applyFilters());
        view.resetFiltersBtn().setOnAction(e -> {
            view.fromDatePicker().setValue(null);
            view.toDatePicker().setValue(null);
            view.maxPriceField().clear();
        });

        // my bookings tab
        view.refreshBookingsBtn().setOnAction(e -> refreshMyBookings());
        view.cancelBookingBtn().setOnAction(e -> cancelMyBooking());
        view.rescheduleBookingBtn().setOnAction(e -> rescheduleMyBooking());
        view.leaveReviewBtn().setOnAction(e -> showReviewDialog());

        // auto-load bookings when tab is opened
        view.tabPane().getSelectionModel().selectedItemProperty().addListener((obs, old, tab) -> {
            if (tab != null && "Мои бронирования".equals(tab.getText())) {
                refreshMyBookings();
            }
        });
    }

    // ── Events tab ────────────────────────────────────────────────────────────

    public void refresh() {
        view.refreshButton().setDisable(true);
        runAsync(() -> {
            Long userId = asLong(currentUser.get("userId"));
            Response resp = client.sendRequest(Request.of(userId, "event.available", Map.of()));
            if (!resp.isOk()) throw new RuntimeException(resp.getError() != null ? resp.getError() : "Failed to load events");
            Object obj = resp.getData() != null ? resp.getData().get("events") : null;
            if (!(obj instanceof List<?> list)) throw new RuntimeException("Invalid response: missing events");
            //noinspection unchecked
            return (List<Map<String, Object>>) (List<?>) list;
        }, events -> {
            view.refreshButton().setDisable(false);
            allEvents = events;
            applyFilters();
        }, "Ошибка загрузки мероприятий",
           () -> view.refreshButton().setDisable(false));
    }

    private void applyFilters() {
        LocalDate from   = view.fromDatePicker().getValue();
        LocalDate to     = view.toDatePicker().getValue();
        String maxPriceS = view.maxPriceField().getText().trim();
        BigDecimal maxPrice = null;
        if (!maxPriceS.isEmpty()) {
            try { maxPrice = new BigDecimal(maxPriceS); } catch (NumberFormatException ignored) { }
        }

        final BigDecimal mp = maxPrice;
        List<Map<String, Object>> filtered = new ArrayList<>();
        for (Map<String, Object> e : allEvents) {
            if (from != null) {
                LocalDateTime start = parseDateTime(e.get("startDateTime"));
                if (start != null && start.toLocalDate().isBefore(from)) continue;
            }
            if (to != null) {
                LocalDateTime start = parseDateTime(e.get("startDateTime"));
                if (start != null && start.toLocalDate().isAfter(to)) continue;
            }
            if (mp != null) {
                Object priceObj = e.get("price");
                if (priceObj != null) {
                    BigDecimal price = null;
                    if (priceObj instanceof Number n) {
                        price = BigDecimal.valueOf(n.doubleValue());
                    } else {
                        try { price = new BigDecimal(String.valueOf(priceObj)); } catch (NumberFormatException ignored) { }
                    }
                    if (price != null && price.compareTo(mp) > 0) continue;
                }
            }
            filtered.add(e);
        }
        view.eventsList().getItems().setAll(filtered);
    }

    private void createBooking() {
        Map<String, Object> selected = view.eventsList().getSelectionModel().getSelectedItem();
        if (selected == null) { showError("Бронирование", "Выберите мероприятие"); return; }

        Long userId  = asLong(currentUser.get("userId"));
        Long eventId = asLong(selected.get("eventId"));
        int seats    = view.seatsSpinner().getValue();

        if (userId == null || eventId == null) {
            showError("Бронирование", "Некорректные данные пользователя/мероприятия");
            return;
        }

        view.bookButton().setDisable(true);
        runAsync(() -> {
            Response resp = client.sendRequest(Request.of(userId, "booking.create", Map.of(
                    "userId", userId, "eventId", eventId, "seatsCount", seats)));
            if (!resp.isOk()) throw new RuntimeException(resp.getError() != null ? resp.getError() : "Booking failed");
            return null;
        }, unused -> {
            view.bookButton().setDisable(false);
            Alert ok = new Alert(Alert.AlertType.INFORMATION, "Бронирование создано", ButtonType.OK);
            ok.setHeaderText(null);
            ok.showAndWait();
            refresh();
        }, "Ошибка бронирования",
           () -> view.bookButton().setDisable(false));
    }

    // ── My bookings tab ───────────────────────────────────────────────────────

    public void refreshMyBookings() {
        view.refreshBookingsBtn().setDisable(true);
        Long userId = asLong(currentUser.get("userId"));
        runAsync(() -> {
            Response resp = client.sendRequest(Request.of(userId, "booking.getByUser",
                    Map.of("userId", userId)));
            if (!resp.isOk()) throw new RuntimeException(resp.getError() != null ? resp.getError() : "Failed to load bookings");
            Object obj = resp.getData() != null ? resp.getData().get("bookings") : null;
            if (!(obj instanceof List<?> list)) return List.<Map<String, Object>>of();
            //noinspection unchecked
            return (List<Map<String, Object>>) (List<?>) list;
        }, bookings -> {
            view.refreshBookingsBtn().setDisable(false);
            view.myBookingsTable().getItems().setAll(bookings);
        }, "Ошибка загрузки бронирований",
           () -> view.refreshBookingsBtn().setDisable(false));
    }

    private void cancelMyBooking() {
        Map<String, Object> sel = view.myBookingsTable().getSelectionModel().getSelectedItem();
        if (sel == null) { showError("Отмена", "Выберите бронирование"); return; }

        String status = String.valueOf(sel.getOrDefault("status", ""));
        if (!"CREATED".equals(status) && !"CONFIRMED".equals(status)) {
            showError("Отмена", "Отменить можно только бронирования со статусом «Ожидает» или «Подтверждено»");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Отменить выбранное бронирование?", ButtonType.YES, ButtonType.CANCEL);
        confirm.setHeaderText(null);
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.YES) return;

        Long userId    = asLong(currentUser.get("userId"));
        Long bookingId = asLong(sel.get("bookingId"));

        runAsync(() -> {
            Response resp = client.sendRequest(Request.of(userId, "booking.cancel",
                    Map.of("bookingId", bookingId)));
            if (!resp.isOk()) throw new RuntimeException(resp.getError() != null ? resp.getError() : "Cancel failed");
            return null;
        }, unused -> {
            refreshMyBookings();
            refresh();
        }, "Ошибка отмены бронирования");
    }

    private void rescheduleMyBooking() {
        Map<String, Object> sel = view.myBookingsTable().getSelectionModel().getSelectedItem();
        if (sel == null) { showError("Перенос", "Выберите бронирование"); return; }

        String status = String.valueOf(sel.getOrDefault("status", ""));
        if (!"CREATED".equals(status) && !"CONFIRMED".equals(status)) {
            showError("Перенос", "Перенести можно только бронирования со статусом «Ожидает» или «Подтверждено»");
            return;
        }

        List<Map<String, Object>> activeEvents = allEvents.stream()
                .filter(e -> "ACTIVE".equalsIgnoreCase(String.valueOf(e.getOrDefault("status", ""))))
                .toList();

        if (activeEvents.isEmpty()) {
            showError("Нет активных мероприятий", "Сначала обновите список мероприятий");
            return;
        }

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);
        grid.setPadding(new Insets(16));

        ComboBox<Map<String, Object>> eventBox = new ComboBox<>();
        eventBox.getItems().addAll(activeEvents);
        eventBox.setConverter(new StringConverter<>() {
            @Override public String toString(Map<String, Object> m) {
                if (m == null) return "";
                return m.getOrDefault("title", "") + " (" + m.getOrDefault("startDateTime", "") + ")";
            }
            @Override public Map<String, Object> fromString(String s) { return null; }
        });
        grid.addRow(0, new Label("Новое мероприятие *"), eventBox);

        Dialog<Map<String, Object>> dialog = new Dialog<>();
        dialog.setTitle("Перенести бронирование");
        dialog.setResizable(true);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.getDialogPane().setContent(grid);
        dialog.setResultConverter(btn -> {
            if (btn != ButtonType.OK) return null;
            Map<String, Object> data = new HashMap<>();
            data.put("bookingId", asLong(sel.get("bookingId")));
            if (eventBox.getValue() != null)
                data.put("newEventId", asLong(eventBox.getValue().get("eventId")));
            return data;
        });

        dialog.showAndWait().ifPresent(data -> {
            if (data.get("newEventId") == null) { showError("Ошибка", "Выберите мероприятие"); return; }
            Long userId = asLong(currentUser.get("userId"));
            runAsync(() -> {
                Response resp = client.sendRequest(Request.of(userId, "booking.reschedule", data));
                if (!resp.isOk()) throw new RuntimeException(resp.getError() != null ? resp.getError() : "Reschedule failed");
                return null;
            }, unused -> {
                refreshMyBookings();
                refresh();
            }, "Ошибка переноса бронирования");
        });
    }

    // ── Review ────────────────────────────────────────────────────────────────

    private void showReviewDialog() {
        Map<String, Object> sel = view.myBookingsTable().getSelectionModel().getSelectedItem();
        if (sel == null) { showError("Отзыв", "Выберите бронирование"); return; }

        String eventTitle = String.valueOf(sel.getOrDefault("eventTitle", "мероприятие"));
        Long eventId      = asLong(sel.get("eventId"));
        if (eventId == null) { showError("Отзыв", "Не удалось определить мероприятие"); return; }

        // build dialog
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        Label prompt = new Label("Оцените мероприятие: " + eventTitle);
        prompt.setStyle("-fx-font-weight: 600;");
        grid.add(prompt, 0, 0, 2, 1);

        ToggleGroup group = new ToggleGroup();
        HBox radioRow = new HBox(12);
        radioRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        for (int i = 1; i <= 5; i++) {
            RadioButton rb = new RadioButton(String.valueOf(i));
            rb.setToggleGroup(group);
            rb.setUserData(i);
            if (i == 5) rb.setSelected(true);
            radioRow.getChildren().add(rb);
        }
        grid.add(new Label("Оценка (1–5):"), 0, 1);
        grid.add(radioRow, 1, 1);

        TextArea commentArea = new TextArea();
        commentArea.setPromptText("Ваш комментарий (необязательно)");
        commentArea.setPrefRowCount(3);
        commentArea.setWrapText(true);
        grid.add(new Label("Комментарий:"), 0, 2);
        grid.add(commentArea, 1, 2);

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Оставить отзыв");
        dialog.setResizable(true);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.getDialogPane().setContent(grid);

        dialog.showAndWait().ifPresent(btn -> {
            if (btn != ButtonType.OK) return;
            Toggle selected = group.getSelectedToggle();
            if (selected == null) { showError("Отзыв", "Выберите оценку"); return; }
            int rating = (int) selected.getUserData();
            String comment = commentArea.getText().trim();
            Long userId = asLong(currentUser.get("userId"));

            Map<String, Object> payload = new HashMap<>();
            payload.put("eventId", eventId);
            payload.put("rating", rating);
            if (!comment.isEmpty()) payload.put("comment", comment);

            runAsync(() -> {
                Response resp = client.sendRequest(Request.of(userId, "review.create", payload));
                if (!resp.isOk()) throw new RuntimeException(resp.getError() != null ? resp.getError() : "Ошибка отзыва");
                return null;
            }, unused -> {
                Alert ok = new Alert(Alert.AlertType.INFORMATION, "Отзыв успешно оставлен!", ButtonType.OK);
                ok.setHeaderText(null);
                ok.showAndWait();
            }, "Ошибка при отправке отзыва");
        });
    }

    // ── Async ─────────────────────────────────────────────────────────────────

    private <T> void runAsync(Callable<T> work, Consumer<T> onSuccess, String errorTitle) {
        runAsync(work, onSuccess, errorTitle, null);
    }

    private <T> void runAsync(Callable<T> work, Consumer<T> onSuccess, String errorTitle, Runnable onError) {
        Task<T> task = new Task<>() {
            @Override protected T call() throws Exception { return work.call(); }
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

    // ── Helpers ───────────────────────────────────────────────────────────────

    private static LocalDateTime parseDateTime(Object v) {
        if (v == null) return null;
        try { return LocalDateTime.parse(String.valueOf(v)); } catch (Exception ignored) { return null; }
    }

    private static void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message != null ? message : "Неизвестная ошибка");
        alert.showAndWait();
    }

    private static Long asLong(Object v) {
        if (v == null) return null;
        if (v instanceof Number n) return n.longValue();
        try { return Long.parseLong(String.valueOf(v)); } catch (NumberFormatException e) { return null; }
    }
}
