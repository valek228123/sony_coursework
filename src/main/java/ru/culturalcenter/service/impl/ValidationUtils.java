package ru.culturalcenter.service.impl;

import java.util.regex.Pattern;

final class ValidationUtils {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    // Телефон: опциональный «+», затем 7–15 цифр (пробелы, дефисы, скобки разрешены)
    private static final Pattern PHONE_PATTERN =
            Pattern.compile("^\\+?[\\d\\s().\\-]{7,20}$");

    // Пароль: минимум 8 символов, хотя бы одна заглавная буква, хотя бы одна строчная и хотя бы одна цифра
    private static final Pattern PASSWORD_UPPERCASE = Pattern.compile(".*[A-Z].*");
    private static final Pattern PASSWORD_LOWERCASE = Pattern.compile(".*[a-z].*");
    private static final Pattern PASSWORD_DIGIT    = Pattern.compile(".*\\d.*");
    private static final int     PASSWORD_MIN_LEN  = 8;

    private ValidationUtils() {}

    static void requireEmail(String email, String fieldName) {
        if (email == null || email.isBlank()) {
            throw new RuntimeException(fieldName + " обязателен");
        }
        if (!EMAIL_PATTERN.matcher(email.trim()).matches()) {
            throw new RuntimeException("Некорректный адрес электронной почты");
        }
    }

    static void requirePhone(String phone, String fieldName) {
        if (phone == null || phone.isBlank()) return; // телефон необязателен
        if (!PHONE_PATTERN.matcher(phone.trim()).matches()) {
            throw new RuntimeException("Некорректный номер телефона");
        }
    }

    static void requirePassword(String password) {
        if (password == null || password.isBlank()) {
            throw new RuntimeException("Пароль обязателен");
        }
        if (password.length() < PASSWORD_MIN_LEN) {
            throw new RuntimeException("Пароль должен содержать не менее " + PASSWORD_MIN_LEN + " символов");
        }
        if (!PASSWORD_UPPERCASE.matcher(password).matches()) {
            throw new RuntimeException("Пароль должен содержать хотя бы одну заглавную букву");
        }
        if (!PASSWORD_LOWERCASE.matcher(password).matches()) {
            throw new RuntimeException("Пароль должен содержать хотя бы одну строчную букву");
        }
        if (!PASSWORD_DIGIT.matcher(password).matches()) {
            throw new RuntimeException("Пароль должен содержать хотя бы одну цифру");
        }
    }
}