package ru.culturalcenter.service;

public final class RegisterRequest {
    private final String login;
    private final String password;
    private final String email;
    private final String fullName;
    private final String phone;

    public RegisterRequest(String login, String password, String email, String fullName, String phone) {
        this.login = login;
        this.password = password;
        this.email = email;
        this.fullName = fullName;
        this.phone = phone;
    }

    public String getLogin() {
        return login;
    }

    public String getPassword() {
        return password;
    }

    public String getEmail() {
        return email;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPhone() {
        return phone;
    }
}

