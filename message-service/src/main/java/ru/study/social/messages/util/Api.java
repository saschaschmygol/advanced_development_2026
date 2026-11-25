package ru.study.social.messages.util;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public final class Api {
    private Api() {}

    public static long positive(long id) {
        if (id <= 0) {
            throw failure(HttpStatus.BAD_REQUEST, "invalid_id", "ID должен быть положительным");
        }
        return id;
    }

    public static int limit(int value) {
        if (value < 1 || value > 100) {
            throw failure(HttpStatus.BAD_REQUEST, "invalid_limit", "limit должен быть от 1 до 100");
        }
        return value;
    }

    public static String required(String value, String field, int maxLength) {
        if (value == null || value.isBlank() || value.strip().length() > maxLength) {
            throw failure(HttpStatus.BAD_REQUEST, "invalid_input",
                    field + " должен содержать от 1 до " + maxLength + " символов");
        }
        return value.strip();
    }

    public static ResponseStatusException failure(HttpStatus status, String code, String message) {
        return new Failure(status, code, message);
    }

    public static final class Failure extends ResponseStatusException {
        private final String code;

        Failure(HttpStatus status, String code, String message) {
            super(status, message);
            this.code = code;
        }

        public String code() {
            return code;
        }
    }
}
