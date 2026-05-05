package ru.culturalcenter.client.controller;

import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import ru.culturalcenter.client.model.Request;
import ru.culturalcenter.client.model.Response;
import ru.culturalcenter.client.network.NetworkClient;
import ru.culturalcenter.client.view.EmployeeView;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

public final class EmployeeController {
    private final NetworkClient client;
    private final EmployeeView view;
    private final Map<String, Object> currentUser;

    private List<Map<String, Object>> cachedMyEvents = List.of();

    public EmployeeController(NetworkClient client, EmployeeView view, Map<String, Object> currentUser) {
        this.client = Objects.requireNonNull(client, "client");
        this.view = Objects.requireNonNull(view, "view");
        this.currentUser = Objects.requireNonNull(currentUser, "currentUser");
        bind();
    }

    // ── Binding ───────────────────────────────────────────────────────────────

    private void bind() {
        view.refreshAllEventsBtn().setOnAction(e -> refreshAllEvents());
        view.refreshMyEventsBtn().setOnAction(e -> refreshMyEvents());
        view.bookButton().setOnAction(e -> createBooking());

        view.refreshBookingsBtn().setOnAction(e -> refreshBookings());
        view.confirmBtn().setOnAction(e -> changeBookingStatus("booking.confirm"));
        view.rejectBtn().setOnAction(e -> changeBookingStatus("booking.reject"));
        view.attendBtn().setOnAction(e -> changeBookingStatus("attendance.mark"));

        // when an event is selected in the filter ComboBox — load its bookings
        view.eventFilterBox().valueProperty().addListener((obs, old, selected) -> {
            if (selected != null) {
                refreshBookingsByEvent(asLong(selected.get("eventId")));
            }
        });

        view.refreshReviewsBtn().setOnAction(e -> refreshReviews());
        view.viewReviewBtn().setOnAction(e -> showReviewDetail(
                view.reviewsTable().getSelectionModel().getSelectedItem()));
        view.reviewsTable().setOnMouseClicked(e -> {
            if (e.getClickCount() == 2)
                showReviewDetail(view.reviewsTable().getSelectionModel().getSelectedItem());
        });
        view.tabPane().getSelectionModel().selectedItemProperty().addListener((obs, old, tab) -> {
            if (tab != null && "Отзывы".equals(tab.getText())) refreshReviews();
        });
    }

    // ── Initial load ──────────────────────────────────────────────────────────

    public void refresh() {
        refreshAllEvents();
        refreshMyEvents();
        refreshBookings();
    }

    // ── Events ────────────────────────────────────────────────────────────────

    private void refreshAllEvents() {
        view.refreshAllEventsBtn().setDisable(true);
        runAsync(() -> fetchList("event.list", Map.of(), "events"),
        events -> {
            view.refreshAllEventsBtn().setDisable(false);
            view.allEventsList().getItems().setAll(events);
        }, "Ошибка загрузки мероприятий",
           () -> view.refreshAllEventsBtn().setDisable(false));
    }

    private void refreshMyEvents() {
        view.refreshMyEventsBtn().setDisable(true);
        runAsync(() -> fetchList("event.myEvents", Map.of(), "events"),
        events -> {
            view.refreshMyEventsBtn().setDisable(false);
            cachedMyEvents = events;
            view.myEventsList().getItems().setAll(events);
            Map<String, Object> prevSelected = view.eventFilterBox().getValue();
            view.eventFilterBox().getItems().setAll(events);
            if (prevSelected != null) {
                Long prevId = asLong(prevSelected.get("eventId"));
                events.stream()
                        .filter(e -> Objects.equals(asLong(e.get("eventId")), prevId))
                        .findFirst()
                        .ifPresent(view.eventFilterBox()::setValue);
            }
        }, "Ошибка загрузки моих мероприятий",
           () -> view.refreshMyEventsBtn().setDisable(false));
    }

    private void createBooking() {
        // booking can be made from either list — check both
        Map<String, Object> selected = view.allEventsList().getSelectionModel().getSelectedItem();
        if (selected == null) selected = view.myEventsList().getSelectionModel().getSelectedItem();
        if (selected == null) { showError("Бронирование", "Выберите мероприятие"); return; }

        Long userId  = asLong(currentUser.get("userId"));
        Long eventId = asLong(selected.get("eventId"));
        if (userId == null || eventId == null) { showError("Бронирование", "Некорректные данные"); return; }
        int seats = view.seatsSpinner().getValue();

        view.bookButton().setDisable(true);
        final Long fEventId = eventId;
        runAsync(() -> {
            Response resp = client.sendRequest(Request.of(userId, "booking.create", Map.of(
                    "userId", userId, "eventId", fEventId, "seatsCount", seats)));
            if (!resp.isOk()) throw new RuntimeException(resp.getError() != null ? resp.getError() : "Ошибка бронирования");
            return null;
        }, unused -> {
            view.bookButton().setDisable(false);
            Alert ok = new Alert(Alert.AlertType.INFORMATION, "Бронирование создано", ButtonType.OK);
            ok.setHeaderText(null);
            ok.showAndWait();
            refreshAllEvents();
        }, "Ошибка бронирования",
           () -> view.bookButton().setDisable(false));
    }

    // ── Bookings ──────────────────────────────────────────────────────────────

    private void refreshBookings() {
        view.refreshBookingsBtn().setDisable(true);
        runAsync(() -> fetchList("booking.list", Map.of(), "bookings"),
        bookings -> {
            view.refreshBookingsBtn().setDisable(false);
            view.bookingsTable().getItems().setAll(bookings);
        }, "Ошибка загрузки бронирований",
           () -> view.refreshBookingsBtn().setDisable(false));
    }

    private void refreshBookingsByEvent(Long eventId) {
        if (eventId == null) return;
        view.refreshBookingsBtn().setDisable(true);
        runAsync(() -> fetchList("booking.listByEvent", Map.of("eventId", eventId), "bookings"),
        bookings -> {
            view.refreshBookingsBtn().setDisable(false);
            view.bookingsTable().getItems().setAll(bookings);
        }, "Ошибка загрузки бронирований мероприятия",
           () -> view.refreshBookingsBtn().setDisable(false));
    }

    private void changeBookingStatus(String action) {
        Map<String, Object> selected = view.bookingsTable().getSelectionModel().getSelectedItem();
        if (selected == null) { showError("Бронирование", "Выберите бронирование"); return; }
        Long bookingId = asLong(selected.get("bookingId"));
        if (bookingId == null) { showError("Бронирование", "Некорректный ID"); return; }
        Long userId = asLong(currentUser.get("userId"));

        runAsync(() -> {
            Response resp = client.sendRequest(Request.of(userId, action, Map.of("bookingId", bookingId)));
            if (!resp.isOk()) throw new RuntimeException(resp.getError() != null ? resp.getError() : "Ошибка операции");
            return null;
        }, unused -> {
            // reload the same view that was shown
            Map<String, Object> eventSel = view.eventFilterBox().getValue();
            if (eventSel != null) refreshBookingsByEvent(asLong(eventSel.get("eventId")));
            else refreshBookings();
        }, "Ошибка изменения статуса");
    }

    // ── Reviews ───────────────────────────────────────────────────────────────

    private void refreshReviews() {
        view.refreshReviewsBtn().setDisable(true);
        runAsync(() -> {
            try { return fetchList("review.list", Map.of(), "reviews"); }
            catch (Exception e) { return List.<Map<String, Object>>of(); }
        }, reviews -> {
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

        VBox box = new VBox(10);
        box.setPadding(new Insets(16));
        box.setPrefWidth(400);

        Label lUser  = new Label("Пользователь: " + user);
        Label lEvent = new Label("Мероприятие: " + event);
        Label lDate  = new Label("Дата: " + date);
        Label lStars = new Label("Оценка: " + stars + " (" + rating + "/5)");
        lStars.setStyle("-fx-font-size: 16px;");

        TextArea commentArea = new TextArea(comment);
        commentArea.setEditable(false);
        commentArea.setWrapText(true);
        commentArea.setPrefRowCount(4);

        box.getChildren().addAll(lUser, lEvent, lDate, lStars,
                new Label("Комментарий:"), commentArea);

        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Отзыв #" + review.getOrDefault("reviewId", ""));
        dialog.getDialogPane().setContent(box);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.setResizable(true);
        dialog.showAndWait();
    }

    // ── Async helpers ─────────────────────────────────────────────────────────

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> fetchList(String action, Map<String, Object> payload, String key) throws Exception {
        Long userId = asLong(currentUser.get("userId"));
        Response resp = client.sendRequest(Request.of(userId, action, payload));
        if (!resp.isOk()) throw new RuntimeException(resp.getError() != null ? resp.getError() : "Ошибка: " + action);
        Object obj = resp.getData() != null ? resp.getData().get(key) : null;
        if (obj instanceof List<?> list) return (List<Map<String, Object>>) list;
        return List.of();
    }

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
