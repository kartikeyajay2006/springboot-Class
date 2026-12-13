package com.devconnect.DevConnect.service.Impl;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

final class RequestChecks {
    private RequestChecks() {
    }

    static String requiredText(String value, String field, int maxLength) {
        String result = optionalText(value, field, maxLength);
        if (result == null) {
            throw badRequest(field + " is required");
        }
        return result;
    }

    static String optionalText(String value, String field, int maxLength) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String result = value.trim();
        if (result.length() > maxLength) {
            throw badRequest(field + " must not exceed " + maxLength + " characters");
        }
        return result;
    }

    static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
