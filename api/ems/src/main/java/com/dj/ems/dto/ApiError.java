package com.dj.ems.dto;

import java.time.Instant;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

public record ApiError(Instant timestamp, int status, String error, String message, String path,
                       Map<String, String> fieldErrors) {
    public static ApiError of(HttpStatusCode status, String message, String path) {
        return of(status, message, path, Map.of());
    }

    public static ApiError of(HttpStatusCode status, String message, String path, Map<String, String> fieldErrors) {
        HttpStatus known = HttpStatus.resolve(status.value());
        return new ApiError(Instant.now(), status.value(), known == null ? "Request failed" : known.getReasonPhrase(),
                message, path, fieldErrors);
    }
}
