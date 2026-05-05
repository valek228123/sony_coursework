package ru.culturalcenter.client.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public final class LoginView {
    private final Button authModeButton = new Button("Авторизация");
    private final Button registerModeButton = new Button("Регистрация");

    private final TextField loginField = new TextField();
    private final PasswordField passwordField = new PasswordField();
    private final TextField emailField = new TextField();
    private final TextField fullNameField = new TextField();
    private final TextField phoneField = new TextField();

    private final Button loginButton = new Button("Войти");
    private final Button registerButton = new Button("Создать аккаунт");

    private final BorderPane root;
    private final GridPane form;
    private final Label title;
    private final Label subtitle;

    private boolean registerMode;

    public LoginView() {
        loginField.setPromptText("Логин");
        passwordField.setPromptText("Пароль");
        emailField.setPromptText("Email");
        fullNameField.setPromptText("Полное имя");
        phoneField.setPromptText("Телефон (необязательно)");

        loginField.setPrefWidth(320);
        passwordField.setPrefWidth(320);
        emailField.setPrefWidth(320);
        fullNameField.setPrefWidth(320);
        phoneField.setPrefWidth(320);

        loginButton.getStyleClass().add("cc-primary");
        loginButton.setDefaultButton(true);
        loginButton.setPrefWidth(320);
        registerButton.getStyleClass().add("cc-primary");
        registerButton.setPrefWidth(320);

        authModeButton.getStyleClass().add("cc-secondary");
        registerModeButton.getStyleClass().add("cc-secondary");

        form = new GridPane();
        form.setHgap(10);
        form.setVgap(12);

        HBox modeSwitch = new HBox(10, authModeButton, registerModeButton);
        modeSwitch.setAlignment(Pos.CENTER);

        HBox actions = new HBox(loginButton, registerButton);
        actions.setAlignment(Pos.CENTER);

        title = new Label("Вход");
        title.getStyleClass().add("cc-title");
        subtitle = new Label("Введите логин и пароль, чтобы продолжить");
        subtitle.getStyleClass().add("cc-subtitle");

        VBox card = new VBox(14, title, subtitle, modeSwitch, form, actions);
        card.getStyleClass().add("cc-card");
        card.setMaxWidth(520);

        root = new BorderPane();
        root.setPadding(new Insets(24));
        root.setCenter(card);
        BorderPane.setAlignment(card, Pos.CENTER);

        setRegisterMode(false);
    }

    public Parent root() {
        return root;
    }

    public TextField loginField() {
        return loginField;
    }

    public PasswordField passwordField() {
        return passwordField;
    }

    public Button loginButton() {
        return loginButton;
    }

    public Button registerButton() {
        return registerButton;
    }

    public Button authModeButton() {
        return authModeButton;
    }

    public Button registerModeButton() {
        return registerModeButton;
    }

    public TextField emailField() {
        return emailField;
    }

    public TextField fullNameField() {
        return fullNameField;
    }

    public TextField phoneField() {
        return phoneField;
    }

    public boolean isRegisterMode() {
        return registerMode;
    }

    public void setRegisterMode(boolean registerMode) {
        this.registerMode = registerMode;
        form.getChildren().clear();
        if (registerMode) {
            title.setText("Регистрация");
            subtitle.setText("Создайте аккаунт, чтобы войти в систему");
            form.addRow(0, new Label("Логин"), loginField);
            form.addRow(1, new Label("Пароль"), passwordField);
            form.addRow(2, new Label("Email"), emailField);
            form.addRow(3, new Label("Имя"), fullNameField);
            form.addRow(4, new Label("Телефон"), phoneField);
        } else {
            title.setText("Вход");
            subtitle.setText("Введите логин и пароль, чтобы продолжить");
            form.addRow(0, new Label("Логин"), loginField);
            form.addRow(1, new Label("Пароль"), passwordField);
        }
        loginButton.setVisible(!registerMode);
        loginButton.setManaged(!registerMode);
        registerButton.setVisible(registerMode);
        registerButton.setManaged(registerMode);
    }
}

