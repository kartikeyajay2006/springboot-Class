package com.devconnect.DevConnect.exception;

import com.devconnect.DevConnect.controller.ApiExceptionHandler;
import com.devconnect.DevConnect.dto.ErrorResponseDTO;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.web.ErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import java.util.LinkedHashMap;
import java.util.Map;

// Existing JSON, status and database-constraint handling stays in the base class.
@RestControllerAdvice
public class GlobalExceptionHandler extends ApiExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponseDTO> handleResourceNotFoundException(
            ResourceNotFoundException exception, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ErrorResponseDTO(
                404, "Not Found", exception.getMessage(), request.getRequestURI()));
    }

    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<ErrorResponseDTO> handleDuplicateResourceException(
            DuplicateResourceException exception, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ErrorResponseDTO(
                409, "Conflict", exception.getMessage(), request.getRequestURI()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponseDTO> handleMethodArgumentNotValidException(
            MethodArgumentNotValidException exception, HttpServletRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        exception.getBindingResult().getFieldErrors().forEach(error -> errors.putIfAbsent(
                error.getField(), error.getDefaultMessage() == null ? "Invalid value" : error.getDefaultMessage()));
        return ResponseEntity.badRequest().body(new ErrorResponseDTO(
                400, "Bad Request", "Request validation failed", request.getRequestURI(), errors));
    }

    @ExceptionHandler(TypeMismatchException.class)
    public ResponseEntity<ErrorResponseDTO> handleTypeMismatch(
            TypeMismatchException exception, HttpServletRequest request) {
        return ResponseEntity.badRequest().body(new ErrorResponseDTO(
                400, "Bad Request", "Invalid path or query parameter type", request.getRequestURI()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseDTO> handleException(Exception exception, HttpServletRequest request) {
        // Framework HTTP errors must keep their status and headers rather than become 500s.
        if (exception instanceof ErrorResponse response) {
            int code = response.getStatusCode().value();
            HttpStatus status = HttpStatus.resolve(code);
            String reason = status == null ? "HTTP Error" : status.getReasonPhrase();
            String message = code >= 500 ? "Something went wrong. Please try again later"
                    : response.getBody().getDetail();
            return ResponseEntity.status(response.getStatusCode()).headers(response.getHeaders())
                    .body(new ErrorResponseDTO(code, reason, message, request.getRequestURI()));
        }
        logger.error("Unexpected request failure at {}", request.getRequestURI(), exception);
        return ResponseEntity.internalServerError().body(new ErrorResponseDTO(
                500, "Internal Server Error", "Something went wrong. Please try again later", request.getRequestURI()));
    }
}
