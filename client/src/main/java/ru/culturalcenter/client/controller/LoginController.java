package ru.culturalcenter.client.controller;

import javafx.concurrent.Task;
import javafx.scene.control.Alert;
import ru.culturalcenter.client.model.Request;
import ru.culturalcenter.client.model.Response;
import ru.culturalcenter.client.network.NetworkClient;
import ru.culturalcenter.client.view.LoginView;

import java.io.IOException;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

public final class LoginController {
    private final NetworkClient client;
    private final LoginView view;
    private final Consumer<Map<String, Object>> onLoginSuccess;

    public LoginController(NetworkClient client, LoginView view, Consumer<Map<String, Object>> onLoginSuccess) {
        this.client = Objects.requireNonNull(client, "client");
        this.view = Objects.requireNonNull(view, "view");
        this.onLoginSuccess = Objects.requireNonNull(onLoginSuccess, "onLoginSuccess");
        bind();
    }

    private void bind() {
        view.authModeButton().setOnAction(e -> view.setRegisterMode(false));
        view.registerModeButton().setOnAction(e -> view.setRegisterMode(true));
        view.loginButton().setOnAction(e -> login());
        view.passwordField().setOnAction(e -> login());
        view.registerButton().setOnAction(e -> register());
    }

    private void login() {
        String login = view.loginField().getText() != null ? view.loginField().getText().trim() : "";
        String password = view.passwordField().getText() != null ? view.passwordField().getText() : "";

        view.loginButton().setDisable(true);

        Task<Map<String, Object>> task = new Task<>() {
            @Override
            protected Map<String, Object> call() throws Exception {
                Request req = Request.of("auth.login", Map.of("login", login, "password", password));
                Response resp = client.sendRequest(req);
                if (!resp.isOk()) {
                    throw new RuntimeException(resp.getError() != null ? resp.getError() : "Ошибка входа");
                }
                Object userObj = resp.getData() != null ? resp.getData().get("user") : null;
                if (!(userObj instanceof Map)) {
                    throw new RuntimeException("Некорректный ответ сервера");
                }
                //noinspection unchecked
                return (Map<String, Object>) userObj;
            }
        };

        task.setOnSucceeded(e -> {
            view.loginButton().setDisable(false);
            onLoginSuccess.accept(task.getValue());
        });
        task.setOnFailed(e -> {
            view.loginButton().setDisable(false);
            Throwable ex = task.getException();
            showError("Ошибка входа", ex != null ? ex.getMessage() : "Неизвестная ошибка");
        });

        Thread t = new Thread(task, "login-task");
        t.setDaemon(true);
        t.start();
    }

    private void register() {
        String login = view.loginField().getText() != null ? view.loginField().getText().trim() : "";
        String password = view.passwordField().getText() != null ? view.passwordField().getText() : "";
        String email = view.emailField().getText() != null ? view.emailField().getText().trim() : "";
        String fullName = view.fullNameField().getText() != null ? view.fullNameField().getText().trim() : "";
        String phone = view.phoneField().getText() != null ? view.phoneField().getText().trim() : "";

        view.registerButton().setDisable(true);

        Task<Map<String, Object>> task = new Task<>() {
            @Override
            protected Map<String, Object> call() throws Exception {
                Request req = Request.of("auth.register", Map.of(
                        "login", login,
                        "password", password,
                        "email", email,
                        "fullName", fullName,
                        "phone", phone
                ));
                Response resp = client.sendRequest(req);
                if (!resp.isOk()) {
                    throw new RuntimeException(resp.getError() != null ? resp.getError() : "Ошибка регистрации");
                }
                Object userObj = resp.getData() != null ? resp.getData().get("user") : null;
                if (!(userObj instanceof Map)) {
                    throw new RuntimeException("Некорректный ответ сервера");
                }
                //noinspection unchecked
                return (Map<String, Object>) userObj;
            }
        };

        task.setOnSucceeded(e -> {
            view.registerButton().setDisable(false);
            Map<String, Object> user = task.getValue();
            String registeredLogin = user.get("login") instanceof String s ? s : view.loginField().getText().trim();
            view.setRegisterMode(false);
            view.loginField().setText(registeredLogin);
            view.passwordField().clear();
            Alert ok = new Alert(Alert.AlertType.INFORMATION);
            ok.setTitle("Регистрация");
            ok.setHeaderText(null);
            ok.setContentText("Аккаунт создан. Введите пароль для входа.");
            ok.showAndWait();
        });
        task.setOnFailed(e -> {
            view.registerButton().setDisable(false);
            Throwable ex = task.getException();
            showError("Ошибка регистрации", ex != null ? ex.getMessage() : "Неизвестная ошибка");
        });

        Thread t = new Thread(task, "register-task");
        t.setDaemon(true);
        t.start();
    }

    private static void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}

