package ru.culturalcenter.client;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
import ru.culturalcenter.client.controller.AdminController;
import ru.culturalcenter.client.controller.EmployeeController;
import ru.culturalcenter.client.controller.EventController;
import ru.culturalcenter.client.controller.LoginController;
import ru.culturalcenter.client.network.NetworkClient;
import ru.culturalcenter.client.view.AdminView;
import ru.culturalcenter.client.view.EmployeeView;
import ru.culturalcenter.client.view.EventsView;
import ru.culturalcenter.client.view.LoginView;

import java.io.IOException;
import java.util.Map;

public final class App extends Application {
    private NetworkClient client;

    @Override
    public void start(Stage stage) throws Exception {
        // можно заменить на args/конфиг при необходимости
        String host = "127.0.0.1";
        int port = 5050;

        try {
            client = new NetworkClient(host, port);
        } catch (IOException e) {
            throw new RuntimeException("Не удалось подключиться к серверу " + host + ":" + port, e);
        }

        stage.setTitle("Cultural Center Client");
        stage.setWidth(900);
        stage.setHeight(600);

        showLogin(stage);
        stage.show();
    }

    private void showLogin(Stage stage) {
        LoginView view = new LoginView();
        new LoginController(client, view, user -> showMain(stage, user));
        Scene scene = new Scene(view.root());
        scene.getStylesheets().add(App.class.getResource("/styles.css").toExternalForm());
        stage.setScene(scene);
    }

    private void showMain(Stage stage, Map<String, Object> user) {
        String role = user.get("role") instanceof String s ? s : "";
        switch (role) {
            case "ADMIN"    -> showAdmin(stage, user);
            case "EMPLOYEE" -> showEmployee(stage, user);
            default         -> showEvents(stage, user);
        }
    }

    private void showEmployee(Stage stage, Map<String, Object> user) {
        EmployeeView view = new EmployeeView();
        EmployeeController controller = new EmployeeController(client, view, user);
        view.logoutBtn().setOnAction(e -> showLogin(stage));
        Scene scene = new Scene(view.root(), 900, 600);
        scene.getStylesheets().add(App.class.getResource("/styles.css").toExternalForm());
        stage.setScene(scene);
        controller.refresh();
    }

    private void showAdmin(Stage stage, Map<String, Object> user) {
        AdminView view = new AdminView();
        AdminController controller = new AdminController(client, view, user);
        view.logoutBtn().setOnAction(e -> showLogin(stage));
        Scene scene = new Scene(view.root(), 1100, 650);
        scene.getStylesheets().add(App.class.getResource("/styles.css").toExternalForm());
        stage.setScene(scene);
        controller.refreshEvents();
        controller.refreshUsers();
        controller.refreshVenues();
        controller.refreshEmployees();
        controller.refreshBookings();
    }

    private void showEvents(Stage stage, Map<String, Object> user) {
        EventsView view = new EventsView();
        EventController controller = new EventController(client, view, user);
        view.logoutBtn().setOnAction(e -> showLogin(stage));
        Scene scene = new Scene(view.root());
        scene.getStylesheets().add(App.class.getResource("/styles.css").toExternalForm());
        stage.setScene(scene);
        controller.refresh();
    }

    @Override
    public void stop() throws Exception {
        if (client != null) {
            try {
                client.close();
            } catch (IOException ignored) {
                // ignore
            }
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}

