package com.campus.CampusTechHub.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatusCode;

import java.time.Instant;

public record ApiError(Instant timestamp, int status, String error, String message, String path) {

    public static ApiError of(HttpStatusCode status, String message, HttpServletRequest request) {
        var standard = org.springframework.http.HttpStatus.resolve(status.value());
        return new ApiError(Instant.now(), status.value(),
                standard == null ? "HTTP " + status.value() : standard.getReasonPhrase(),
                message, request.getRequestURI());
    }
}
