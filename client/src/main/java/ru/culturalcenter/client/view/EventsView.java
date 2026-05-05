package ru.culturalcenter.client.view;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

public final class EventsView {

    // ── Events tab ────────────────────────────────────────────────────────────
    private final ListView<Map<String, Object>> eventsList = new ListView<>(FXCollections.observableArrayList());
    private final Button refreshButton = new Button("Обновить");

    // Filters
    private final DatePicker fromDatePicker  = new DatePicker();
    private final DatePicker toDatePicker    = new DatePicker();
    private final TextField  maxPriceField   = new TextField();
    private final Button     resetFiltersBtn = new Button("Сбросить фильтры");

    // Booking form
    private final Spinner<Integer> seatsSpinner = new Spinner<>();
    private final Button bookButton = new Button("Забронировать");

    // Logout
    private final Button logoutBtn = new Button("Выйти");

    // ── My bookings tab ───────────────────────────────────────────────────────
    private final TableView<Map<String, Object>> myBookingsTable = new TableView<>(FXCollections.observableArrayList());
    private final Button refreshBookingsBtn   = new Button("Обновить");
    private final Button cancelBookingBtn     = new Button("Отменить бронь");
    private final Button rescheduleBookingBtn = new Button("Перенести бронь");
    private final Button leaveReviewBtn       = new Button("Оставить отзыв");

    // ── Root ──────────────────────────────────────────────────────────────────
    private final TabPane tabPaneRoot;
    private final VBox root;

    public EventsView() {
        seatsSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 100, 1));
        seatsSpinner.setEditable(true);
        seatsSpinner.setPrefWidth(120);

        refreshButton.getStyleClass().add("cc-secondary");
        bookButton.getStyleClass().add("cc-primary");
        logoutBtn.getStyleClass().add("cc-secondary");

        tabPaneRoot = new TabPane(buildEventsTab(), buildMyBookingsTab());
        tabPaneRoot.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        root = new VBox(tabPaneRoot);
        VBox.setVgrow(tabPaneRoot, Priority.ALWAYS);
    }

    // ── Events tab ────────────────────────────────────────────────────────────

    private Tab buildEventsTab() {
        eventsList.setPlaceholder(new Label("Нет мероприятий"));
        eventsList.setCellFactory(lv -> new EventCell());

        // filter bar
        fromDatePicker.setPromptText("С даты");
        fromDatePicker.setPrefWidth(140);
        toDatePicker.setPromptText("По дату");
        toDatePicker.setPrefWidth(140);
        maxPriceField.setPromptText("Макс. цена");
        maxPriceField.setPrefWidth(110);
        resetFiltersBtn.getStyleClass().add("cc-secondary");

        HBox filterBar = new HBox(8,
                new Label("С:"), fromDatePicker,
                new Label("По:"), toDatePicker,
                new Label("Цена ≤"), maxPriceField,
                resetFiltersBtn);
        filterBar.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label("Мероприятия");
        title.getStyleClass().add("cc-title");

        HBox top = new HBox(10, title, refreshButton);
        top.setAlignment(Pos.CENTER_LEFT);

        HBox bookingBar = new HBox(10, new Label("Мест:"), seatsSpinner, bookButton);
        bookingBar.setAlignment(Pos.CENTER_LEFT);

        VBox content = new VBox(10, top, filterBar, eventsList, bookingBar);
        content.setPadding(new Insets(14));
        VBox.setVgrow(eventsList, Priority.ALWAYS);

        return new Tab("Мероприятия", content);
    }

    // ── My bookings tab ───────────────────────────────────────────────────────

    @SuppressWarnings("unchecked")
    private Tab buildMyBookingsTab() {
        myBookingsTable.setPlaceholder(new Label("Нет бронирований"));
        myBookingsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        myBookingsTable.getColumns().addAll(
                strCol("ID",           "bookingId"),
                strCol("Мероприятие",  "eventTitle"),
                strCol("Мест",         "seatsCount"),
                statusCol(),
                strCol("Сумма",        "totalPrice"),
                dateTimeCol("Создано", "createdAt")
        );

        refreshBookingsBtn.getStyleClass().add("cc-secondary");
        cancelBookingBtn.getStyleClass().add("cc-secondary");
        rescheduleBookingBtn.getStyleClass().add("cc-secondary");
        leaveReviewBtn.getStyleClass().add("cc-primary");
        cancelBookingBtn.setDisable(true);
        rescheduleBookingBtn.setDisable(true);
        leaveReviewBtn.setDisable(true);

        // update button states on selection change
        myBookingsTable.getSelectionModel().selectedItemProperty().addListener((obs, old, sel) -> {
            boolean actionable = sel != null && isActionableStatus(sel);
            cancelBookingBtn.setDisable(!actionable);
            rescheduleBookingBtn.setDisable(!actionable);
            leaveReviewBtn.setDisable(sel == null || !isAttended(sel));
        });

        Region toolbarSpacer = new Region();
        HBox.setHgrow(toolbarSpacer, Priority.ALWAYS);
        HBox toolbar = new HBox(8, refreshBookingsBtn, cancelBookingBtn, rescheduleBookingBtn, leaveReviewBtn, toolbarSpacer, logoutBtn);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        VBox content = new VBox(10, toolbar, myBookingsTable);
        content.setPadding(new Insets(14));
        VBox.setVgrow(myBookingsTable, Priority.ALWAYS);

        return new Tab("Мои бронирования", content);
    }

    private static boolean isActionableStatus(Map<String, Object> booking) {
        Object raw = booking.get("status");
        if (raw == null) return false;
        String s = String.valueOf(raw);
        return "CREATED".equals(s) || "CONFIRMED".equals(s);
    }

    private static boolean isAttended(Map<String, Object> booking) {
        Object raw = booking.get("status");
        return raw != null && "ATTENDED".equals(String.valueOf(raw));
    }

    // ── Column helpers ────────────────────────────────────────────────────────

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private static TableColumn<Map<String, Object>, String> dateTimeCol(String header, String key) {
        TableColumn<Map<String, Object>, String> col = new TableColumn<>(header);
        col.setCellValueFactory(cd -> {
            Object v = cd.getValue().get(key);
            if (v == null) return new SimpleStringProperty("");
            String s = String.valueOf(v);
            try {
                return new SimpleStringProperty(LocalDateTime.parse(s).format(DT_FMT));
            } catch (Exception e) {
                return new SimpleStringProperty(s);
            }
        });
        return col;
    }

    @SuppressWarnings("unchecked")
    private static TableColumn<Map<String, Object>, String> strCol(String header, String key) {
        TableColumn<Map<String, Object>, String> col = new TableColumn<>(header);
        col.setCellValueFactory(cd -> new SimpleStringProperty(
                String.valueOf(cd.getValue().getOrDefault(key, ""))));
        return col;
    }

    private static TableColumn<Map<String, Object>, String> statusCol() {
        TableColumn<Map<String, Object>, String> col = new TableColumn<>("Статус");
        col.setCellValueFactory(cd -> {
            Object raw = cd.getValue().get("status");
            return new SimpleStringProperty(humanStatus(raw != null ? String.valueOf(raw) : ""));
        });
        return col;
    }

    private static String humanStatus(String s) {
        return switch (s) {
            case "CREATED"   -> "Ожидает подтверждения";
            case "CONFIRMED" -> "Подтверждено";
            case "CANCELLED" -> "Отменено";
            case "REJECTED"  -> "Отклонено";
            case "ATTENDED"  -> "Посещено";
            case "PAID"      -> "Оплачено";
            default          -> s;
        };
    }

    // ── Getters ───────────────────────────────────────────────────────────────

    public Parent root() { return root; }
    public TabPane tabPane() { return tabPaneRoot; }

    // Events tab
    public ListView<Map<String, Object>> eventsList()    { return eventsList; }
    public Button refreshButton()                        { return refreshButton; }
    public Spinner<Integer> seatsSpinner()               { return seatsSpinner; }
    public Button bookButton()                           { return bookButton; }
    public DatePicker fromDatePicker()                   { return fromDatePicker; }
    public DatePicker toDatePicker()                     { return toDatePicker; }
    public TextField maxPriceField()                     { return maxPriceField; }
    public Button resetFiltersBtn()                      { return resetFiltersBtn; }
    public Button logoutBtn()                            { return logoutBtn; }

    // My bookings tab
    public TableView<Map<String, Object>> myBookingsTable() { return myBookingsTable; }
    public Button refreshBookingsBtn()                      { return refreshBookingsBtn; }
    public Button cancelBookingBtn()                        { return cancelBookingBtn; }
    public Button rescheduleBookingBtn()                    { return rescheduleBookingBtn; }
    public Button leaveReviewBtn()                          { return leaveReviewBtn; }
}
