package ru.study.social.messages.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import ru.study.social.messages.util.Api;

import java.util.Map;

@RestControllerAdvice
public class ApiErrors {
    @ExceptionHandler(Api.Failure.class)
    ResponseEntity<Map<String, String>> domain(Api.Failure failure) {
        return ResponseEntity.status(failure.getStatusCode())
                .body(Map.of("error", failure.code(), "message", failure.getReason()));
    }

    @ExceptionHandler({
            org.springframework.web.bind.ServletRequestBindingException.class,
            org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class,
            org.springframework.http.converter.HttpMessageNotReadableException.class
    })
    ResponseEntity<Map<String, String>> input(Exception failure) {
        String detail = failure instanceof ErrorResponse response
                ? response.getBody().getDetail()
                : "Проверьте формат параметров и JSON запроса";
        return ResponseEntity.badRequest().body(Map.of("error", "invalid_input", "message", detail));
    }
}
