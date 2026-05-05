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
import javafx.util.StringConverter;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

public final class EmployeeView {

    // ── Events sub-tabs ───────────────────────────────────────────────────────
    private final ListView<Map<String, Object>> allEventsList  = new ListView<>(FXCollections.observableArrayList());
    private final ListView<Map<String, Object>> myEventsList   = new ListView<>(FXCollections.observableArrayList());
    private final Button refreshAllEventsBtn = new Button("Обновить");
    private final Button refreshMyEventsBtn  = new Button("Обновить Мои");

    // Booking form (shared, acts on whichever list is selected)
    private final Spinner<Integer> seatsSpinner;
    private final Button bookButton = new Button("Забронировать");

    // ── Bookings tab ──────────────────────────────────────────────────────────
    private final TableView<Map<String, Object>> bookingsTable = new TableView<>(FXCollections.observableArrayList());
    private final ComboBox<Map<String, Object>> eventFilterBox = new ComboBox<>();
    private final Button refreshBookingsBtn = new Button("Обновить все");
    private final Button confirmBtn   = new Button("Подтвердить");
    private final Button rejectBtn    = new Button("Отклонить");
    private final Button attendBtn    = new Button("Отметить явку");
    private final Button logoutBtn    = new Button("Выйти");

    // ── Reviews tab ───────────────────────────────────────────────────────────
    private final TableView<Map<String, Object>> reviewsTable   = new TableView<>(FXCollections.observableArrayList());
    private final Button refreshReviewsBtn = new Button("Обновить");
    private final Button viewReviewBtn     = new Button("Посмотреть отзыв");

    // ── Root ──────────────────────────────────────────────────────────────────
    private final TabPane tabPaneRoot;
    private final VBox root;

    public EmployeeView() {
        seatsSpinner = new Spinner<>(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 100, 1));
        seatsSpinner.setEditable(true);
        seatsSpinner.setPrefWidth(120);

        logoutBtn.getStyleClass().add("cc-secondary");

        tabPaneRoot = new TabPane(buildEventsTab(), buildBookingsTab(), buildReviewsTab());
        tabPaneRoot.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        root = new VBox(tabPaneRoot);
        VBox.setVgrow(tabPaneRoot, Priority.ALWAYS);
    }

    // ── Events tab (nested TabPane: Все / Мои) ────────────────────────────────

    private Tab buildEventsTab() {
        Tab allTab = buildEventListTab("Все мероприятия", allEventsList, refreshAllEventsBtn);
        Tab myTab  = buildEventListTab("Мои мероприятия",  myEventsList,  refreshMyEventsBtn);

        TabPane inner = new TabPane(allTab, myTab);
        inner.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        bookButton.getStyleClass().add("cc-primary");
        HBox bookingRow = new HBox(10, new Label("Мест:"), seatsSpinner, bookButton);
        bookingRow.setAlignment(Pos.CENTER_LEFT);
        bookingRow.setPadding(new Insets(8, 14, 8, 14));

        VBox content = new VBox(0, inner, bookingRow);
        VBox.setVgrow(inner, Priority.ALWAYS);

        return new Tab("Мероприятия", content);
    }

    private static Tab buildEventListTab(String title, ListView<Map<String, Object>> list, Button refreshBtn) {
        list.setPlaceholder(new Label("Нет мероприятий"));
        list.setCellFactory(lv -> new EventCell());

        refreshBtn.getStyleClass().add("cc-secondary");
        HBox top = new HBox(10, refreshBtn);
        top.setAlignment(Pos.CENTER_LEFT);

        VBox content = new VBox(10, top, list);
        content.setPadding(new Insets(10));
        VBox.setVgrow(list, Priority.ALWAYS);

        return new Tab(title, content);
    }

    // ── Bookings tab ──────────────────────────────────────────────────────────

    private Tab buildBookingsTab() {
        bookingsTable.setPlaceholder(new Label("Выберите мероприятие или нажмите «Обновить все»"));
        bookingsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        bookingsTable.getColumns().addAll(
                strCol("ID",           "bookingId"),
                strCol("Мероприятие",  "eventTitle"),
                strCol("Пользователь", "userLogin"),
                strCol("Мест",         "seatsCount"),
                bookingStatusCol(),
                strCol("Сумма",        "totalPrice")
        );

        eventFilterBox.setPromptText("Фильтр по мероприятию…");
        eventFilterBox.setPrefWidth(280);
        eventFilterBox.setConverter(new StringConverter<>() {
            @Override public String toString(Map<String, Object> m) {
                if (m == null) return "— Все бронирования —";
                return m.getOrDefault("title", "") + " (#" + m.getOrDefault("eventId", "") + ")";
            }
            @Override public Map<String, Object> fromString(String s) { return null; }
        });

        for (Button b : new Button[]{refreshBookingsBtn, confirmBtn, rejectBtn, attendBtn}) {
            b.getStyleClass().add("cc-secondary");
        }

        HBox filterRow = new HBox(8, new Label("Мероприятие:"), eventFilterBox, refreshBookingsBtn);
        filterRow.setAlignment(Pos.CENTER_LEFT);

        Region bookingSpacer = new Region();
        HBox.setHgrow(bookingSpacer, Priority.ALWAYS);
        HBox toolbar = new HBox(8, confirmBtn, rejectBtn, attendBtn, bookingSpacer, logoutBtn);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        VBox content = new VBox(10, filterRow, toolbar, bookingsTable);
        content.setPadding(new Insets(14));
        VBox.setVgrow(bookingsTable, Priority.ALWAYS);

        return new Tab("Бронирования", content);
    }

    // ── Reviews tab ───────────────────────────────────────────────────────────

    private Tab buildReviewsTab() {
        reviewsTable.setPlaceholder(new Label("Нет отзывов"));
        reviewsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        reviewsTable.getColumns().addAll(
                strCol("ID",           "reviewId"),
                strCol("Пользователь", "userLogin"),
                strCol("Мероприятие",  "eventTitle"),
                ratingCol(),
                dateTimeCol("Дата",    "createdAt")
        );

        refreshReviewsBtn.getStyleClass().add("cc-secondary");
        viewReviewBtn.getStyleClass().add("cc-secondary");
        viewReviewBtn.setDisable(true);
        reviewsTable.getSelectionModel().selectedItemProperty().addListener(
                (obs, old, sel) -> viewReviewBtn.setDisable(sel == null));

        HBox toolbar = new HBox(8, refreshReviewsBtn, viewReviewBtn);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        VBox content = new VBox(10, toolbar, reviewsTable);
        content.setPadding(new Insets(14));
        VBox.setVgrow(reviewsTable, Priority.ALWAYS);
        return new Tab("Отзывы", content);
    }

    private static TableColumn<Map<String, Object>, String> ratingCol() {
        TableColumn<Map<String, Object>, String> col = new TableColumn<>("Оценка");
        col.setCellValueFactory(cd -> {
            Object r = cd.getValue().get("rating");
            if (r == null) return new SimpleStringProperty("");
            int rating = r instanceof Number n ? n.intValue() : 0;
            return new SimpleStringProperty("★".repeat(rating) + "☆".repeat(5 - rating));
        });
        return col;
    }

    // ── Column helpers ────────────────────────────────────────────────────────

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private static TableColumn<Map<String, Object>, String> strCol(String header, String key) {
        TableColumn<Map<String, Object>, String> col = new TableColumn<>(header);
        col.setCellValueFactory(cd -> new SimpleStringProperty(
                String.valueOf(cd.getValue().getOrDefault(key, ""))));
        return col;
    }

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

    private static TableColumn<Map<String, Object>, String> bookingStatusCol() {
        TableColumn<Map<String, Object>, String> col = new TableColumn<>("Статус");
        col.setCellValueFactory(cd -> {
            Object raw = cd.getValue().get("status");
            String s = raw != null ? String.valueOf(raw) : "";
            String label = switch (s) {
                case "CREATED"   -> "Ожидает подтверждения";
                case "CONFIRMED" -> "Подтверждено";
                case "CANCELLED" -> "Отменено";
                case "REJECTED"  -> "Отклонено";
                case "ATTENDED"  -> "Посещено";
                case "PAID"      -> "Оплачено";
                default          -> s;
            };
            return new SimpleStringProperty(label);
        });
        return col;
    }

    // ── Getters ───────────────────────────────────────────────────────────────

    public Parent root() { return root; }

    // All events
    public ListView<Map<String, Object>> allEventsList()  { return allEventsList; }
    public Button refreshAllEventsBtn()                   { return refreshAllEventsBtn; }

    // My events
    public ListView<Map<String, Object>> myEventsList()   { return myEventsList; }
    public Button refreshMyEventsBtn()                    { return refreshMyEventsBtn; }

    // Booking form
    public Spinner<Integer> seatsSpinner()                { return seatsSpinner; }
    public Button bookButton()                            { return bookButton; }

    // Bookings tab
    public TableView<Map<String, Object>> bookingsTable() { return bookingsTable; }
    public ComboBox<Map<String, Object>> eventFilterBox() { return eventFilterBox; }
    public Button refreshBookingsBtn()                    { return refreshBookingsBtn; }
    public Button confirmBtn()                            { return confirmBtn; }
    public Button rejectBtn()                             { return rejectBtn; }
    public Button attendBtn()                             { return attendBtn; }
    public Button logoutBtn()                             { return logoutBtn; }

    public TableView<Map<String, Object>> reviewsTable() { return reviewsTable; }
    public Button refreshReviewsBtn()                    { return refreshReviewsBtn; }
    public Button viewReviewBtn()                        { return viewReviewBtn; }
    public TabPane tabPane()                             { return tabPaneRoot; }
}
