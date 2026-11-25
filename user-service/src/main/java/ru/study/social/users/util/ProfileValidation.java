package ru.study.social.users.util;

import org.springframework.http.HttpStatus;
import ru.study.social.users.util.Api;

import java.util.Locale;

public final class ProfileValidation {
    private ProfileValidation() {}

    public static String email(String value) {
        String email = Api.required(value, "email", 255).toLowerCase(Locale.ROOT);
        if (!email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw Api.failure(HttpStatus.BAD_REQUEST, "invalid_email", "Проверьте адрес email");
        }
        return email;
    }

    public static String phone(String value) {
        return value == null || value.isBlank() ? null : Api.required(value, "phone", 40);
    }
}
