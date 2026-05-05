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

public final class AdminView {

    // Events tab
    private final TableView<Map<String, Object>> eventsTable     = new TableView<>(FXCollections.observableArrayList());
    private final Button refreshEventsBtn = new Button("Обновить");
    private final Button createEventBtn   = new Button("Создать");
    private final Button editEventBtn     = new Button("Изменить");
    private final Button deleteEventBtn   = new Button("Удалить");

    // Users tab
    private final TableView<Map<String, Object>> usersTable      = new TableView<>(FXCollections.observableArrayList());
    private final Button refreshUsersBtn  = new Button("Обновить");
    private final Button createUserBtn    = new Button("Создать");
    private final Button editUserBtn      = new Button("Изменить");
    private final Button deleteUserBtn    = new Button("Удалить");

    // Venues tab
    private final TableView<Map<String, Object>> venuesTable     = new TableView<>(FXCollections.observableArrayList());
    private final Button refreshVenuesBtn = new Button("Обновить");
    private final Button createVenueBtn   = new Button("Создать");
    private final Button editVenueBtn     = new Button("Изменить");
    private final Button deleteVenueBtn   = new Button("Удалить");

    // Employees tab
    private final TableView<Map<String, Object>> employeesTable  = new TableView<>(FXCollections.observableArrayList());
    private final Button refreshEmployeesBtn = new Button("Обновить");
    private final Button createEmployeeBtn   = new Button("Создать");
    private final Button editEmployeeBtn     = new Button("Изменить");
    private final Button deleteEmployeeBtn   = new Button("Удалить");
    private final Button linkUserBtn         = new Button("Привязать пользователя");

    // Bookings tab
    private final TableView<Map<String, Object>> bookingsTable    = new TableView<>(FXCollections.observableArrayList());
    private final Button refreshBookingsBtn  = new Button("Обновить");
    private final Button confirmBookingBtn   = new Button("Подтвердить");
    private final Button rejectBookingBtn    = new Button("Отклонить");
    private final Button rescheduleBookingBtn = new Button("Перенести");
    private final Button cancelBookingBtn    = new Button("Отменить");

    // Logout
    private final Button logoutBtn = new Button("Выйти");

    // Report tab
    private final TextArea   reportArea       = new TextArea();
    private final DatePicker reportFromPicker = new DatePicker();
    private final DatePicker reportToPicker   = new DatePicker();
    private final Button     loadReportBtn    = new Button("Сформировать отчёт");

    // Reviews tab
    private final TableView<Map<String, Object>> reviewsTable   = new TableView<>(FXCollections.observableArrayList());
    private final Button refreshReviewsBtn = new Button("Обновить");
    private final Button viewReviewBtn     = new Button("Посмотреть отзыв");

    private final TabPane tabPaneRoot;
    private final VBox root;

    public AdminView() {
        tabPaneRoot = new TabPane(
                buildEventsTab(),
                buildUsersTab(),
                buildVenuesTab(),
                buildEmployeesTab(),
                buildBookingsTab(),
                buildReviewsTab(),
                buildReportTab()
        );
        tabPaneRoot.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        logoutBtn.getStyleClass().add("cc-secondary");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox topBar = new HBox(spacer, logoutBtn);
        topBar.setAlignment(Pos.CENTER_RIGHT);
        topBar.setPadding(new Insets(6, 10, 0, 10));

        root = new VBox(topBar, tabPaneRoot);
        VBox.setVgrow(tabPaneRoot, Priority.ALWAYS);
    }

    private Tab buildEventsTab() {
        eventsTable.setPlaceholder(new Label("Нет мероприятий"));
        eventsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        eventsTable.getColumns().addAll(
                strCol("ID",           "eventId"),
                strCol("Название",     "title"),
                strCol("Тип",          "type"),
                dateTimeCol("Начало",   "startDateTime"),
                strCol("Длит.(мин)",   "durationMinutes"),
                strCol("Макс.мест",    "maxCapacity"),
                strCol("Занято",       "currentBookings"),
                strCol("Цена",         "price"),
                eventStatusCol(),
                strCol("Площадка",     "venueName"),
                strCol("Сотрудник",    "employeeName")
        );
        return buildTab("Мероприятия", eventsTable,
                refreshEventsBtn, createEventBtn, editEventBtn, deleteEventBtn);
    }

    private Tab buildUsersTab() {
        usersTable.setPlaceholder(new Label("Нет пользователей"));
        usersTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        usersTable.getColumns().addAll(
                strCol("ID",      "userId"),
                strCol("Логин",   "login"),
                strCol("Имя",     "fullName"),
                strCol("Email",   "email"),
                strCol("Телефон", "phone"),
                roleCol(),
                strCol("Активен", "isOnline")
        );
        return buildTab("Пользователи", usersTable,
                refreshUsersBtn, createUserBtn, editUserBtn, deleteUserBtn);
    }

    private Tab buildVenuesTab() {
        venuesTable.setPlaceholder(new Label("Нет площадок"));
        venuesTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        venuesTable.getColumns().addAll(
                strCol("ID",          "venueId"),
                strCol("Название",    "name"),
                strCol("Адрес",       "address"),
                strCol("Вместимость", "capacity"),
                strCol("Описание",    "description")
        );
        return buildTab("Площадки", venuesTable,
                refreshVenuesBtn, createVenueBtn, editVenueBtn, deleteVenueBtn);
    }

    private Tab buildEmployeesTab() {
        employeesTable.setPlaceholder(new Label("Нет сотрудников"));
        employeesTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        employeesTable.getColumns().addAll(
                strCol("ID",             "employeeId"),
                strCol("Имя",            "fullName"),
                strCol("Должность",      "position"),
                strCol("Телефон",        "phone"),
                strCol("Email",          "email"),
                strCol("ID пользователя","linkedUserId")
        );
        return buildTab("Сотрудники", employeesTable,
                refreshEmployeesBtn, createEmployeeBtn, editEmployeeBtn, deleteEmployeeBtn, linkUserBtn);
    }

    private Tab buildBookingsTab() {
        bookingsTable.setPlaceholder(new Label("Нет бронирований"));
        bookingsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        bookingsTable.getColumns().addAll(
                strCol("ID",            "bookingId"),
                strCol("Пользователь",  "userLogin"),
                strCol("Мероприятие",   "eventTitle"),
                strCol("Мест",          "seatsCount"),
                bookingStatusCol(),
                strCol("Сумма",         "totalPrice"),
                dateTimeCol("Создано",  "createdAt")
        );
        return buildTab("Бронирования", bookingsTable,
                refreshBookingsBtn, confirmBookingBtn, rejectBookingBtn, rescheduleBookingBtn, cancelBookingBtn);
    }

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

    private Tab buildReportTab() {
        reportArea.setEditable(false);
        reportArea.setPromptText("Нажмите «Сформировать отчёт» для получения данных");
        reportArea.setStyle("-fx-font-family: monospace;");

        java.time.LocalDate today = java.time.LocalDate.now();
        reportFromPicker.setValue(today.withDayOfMonth(1));
        reportToPicker.setValue(today);
        reportFromPicker.setPromptText("С даты");
        reportToPicker.setPromptText("По дату");

        loadReportBtn.getStyleClass().add("cc-secondary");

        HBox dateRow = new HBox(8,
                new Label("С:"), reportFromPicker,
                new Label("По:"), reportToPicker,
                loadReportBtn);
        dateRow.setAlignment(Pos.CENTER_LEFT);

        VBox content = new VBox(10, dateRow, reportArea);
        content.setPadding(new Insets(14));
        VBox.setVgrow(reportArea, Priority.ALWAYS);
        return new Tab("Отчёт", content);
    }

    private static Tab buildTab(String title, TableView<?> table, Button... buttons) {
        for (Button b : buttons) b.getStyleClass().add("cc-secondary");
        HBox toolbar = new HBox(8);
        for (Button b : buttons) toolbar.getChildren().add(b);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        VBox content = new VBox(10, toolbar, table);
        content.setPadding(new Insets(14));
        VBox.setVgrow(table, Priority.ALWAYS);
        return new Tab(title, content);
    }

    @SuppressWarnings("unchecked")
    private static TableColumn<Map<String, Object>, String> strCol(String header, String key) {
        TableColumn<Map<String, Object>, String> col = new TableColumn<>(header);
        col.setCellValueFactory(cd -> new SimpleStringProperty(
                String.valueOf(cd.getValue().getOrDefault(key, ""))));
        return col;
    }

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

    private static TableColumn<Map<String, Object>, String> roleCol() {
        TableColumn<Map<String, Object>, String> col = new TableColumn<>("Роль");
        col.setCellValueFactory(cd -> {
            Object raw = cd.getValue().get("role");
            String s = raw != null ? String.valueOf(raw) : "";
            String label = switch (s) {
                case "CLIENT"   -> "Клиент";
                case "EMPLOYEE" -> "Сотрудник";
                case "ADMIN"    -> "Администратор";
                default         -> s;
            };
            return new SimpleStringProperty(label);
        });
        return col;
    }

    private static TableColumn<Map<String, Object>, String> eventStatusCol() {
        TableColumn<Map<String, Object>, String> col = new TableColumn<>("Статус");
        col.setCellValueFactory(cd -> {
            Object raw = cd.getValue().get("status");
            String s = raw != null ? String.valueOf(raw) : "";
            String label = switch (s) {
                case "ACTIVE"    -> "Активно";
                case "INACTIVE"  -> "Неактивно";
                case "CANCELLED" -> "Отменено";
                default          -> s;
            };
            return new SimpleStringProperty(label);
        });
        return col;
    }

    // Getters

    public Parent root() { return root; }

    public TableView<Map<String, Object>> eventsTable()      { return eventsTable; }
    public Button refreshEventsBtn()  { return refreshEventsBtn; }
    public Button createEventBtn()    { return createEventBtn; }
    public Button editEventBtn()      { return editEventBtn; }
    public Button deleteEventBtn()    { return deleteEventBtn; }

    public TableView<Map<String, Object>> usersTable()       { return usersTable; }
    public Button refreshUsersBtn()   { return refreshUsersBtn; }
    public Button createUserBtn()     { return createUserBtn; }
    public Button editUserBtn()       { return editUserBtn; }
    public Button deleteUserBtn()     { return deleteUserBtn; }

    public TableView<Map<String, Object>> venuesTable()      { return venuesTable; }
    public Button refreshVenuesBtn()  { return refreshVenuesBtn; }
    public Button createVenueBtn()    { return createVenueBtn; }
    public Button editVenueBtn()      { return editVenueBtn; }
    public Button deleteVenueBtn()    { return deleteVenueBtn; }

    public TableView<Map<String, Object>> employeesTable()   { return employeesTable; }
    public Button refreshEmployeesBtn() { return refreshEmployeesBtn; }
    public Button createEmployeeBtn()   { return createEmployeeBtn; }
    public Button editEmployeeBtn()     { return editEmployeeBtn; }
    public Button deleteEmployeeBtn()   { return deleteEmployeeBtn; }
    public Button linkUserBtn()         { return linkUserBtn; }

    public TableView<Map<String, Object>> bookingsTable()    { return bookingsTable; }
    public Button refreshBookingsBtn()   { return refreshBookingsBtn; }
    public Button confirmBookingBtn()    { return confirmBookingBtn; }
    public Button rejectBookingBtn()     { return rejectBookingBtn; }
    public Button rescheduleBookingBtn() { return rescheduleBookingBtn; }
    public Button cancelBookingBtn()     { return cancelBookingBtn; }
    public TabPane tabPane()             { return tabPaneRoot; }

    public TextArea reportArea()          { return reportArea; }
    public Button loadReportBtn()         { return loadReportBtn; }
    public DatePicker reportFromPicker()  { return reportFromPicker; }
    public DatePicker reportToPicker()    { return reportToPicker; }
    public Button logoutBtn()             { return logoutBtn; }

    public TableView<Map<String, Object>> reviewsTable() { return reviewsTable; }
    public Button refreshReviewsBtn()                    { return refreshReviewsBtn; }
    public Button viewReviewBtn()                        { return viewReviewBtn; }
}