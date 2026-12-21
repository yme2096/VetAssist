package com.vetassist.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.Map;
import java.util.NoSuchElementException;

@RestControllerAdvice
public class ApiExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    ResponseEntity<Map<String, String>> forbidden(org.springframework.security.access.AccessDeniedException exception) {
        return ResponseEntity.status(403).body(Map.of("message", "You do not have access to this resource"));
    }

    @ExceptionHandler(NoSuchElementException.class)
    ResponseEntity<Map<String, String>> missing(NoSuchElementException exception) {
        return ResponseEntity.status(404).body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(com.vetassist.service.GuestCaseRateLimitException.class)
    ResponseEntity<Map<String, String>> guestRateLimit(com.vetassist.service.GuestCaseRateLimitException exception) {
        return ResponseEntity.status(429).header("Retry-After", "3600")
                .body(Map.of("message", "Too many non-emergency guest checks. Please sign in to continue."));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<Map<String, String>> routeMissing(NoResourceFoundException exception) {
        return ResponseEntity.status(404).body(Map.of("message", "The requested resource was not found"));
    }

    @ExceptionHandler(org.springframework.dao.DataIntegrityViolationException.class)
    ResponseEntity<Map<String,String>> conflict(org.springframework.dao.DataIntegrityViolationException exception) {
        return ResponseEntity.status(409).body(Map.of("message","This request conflicts with a saved record. Retry the unchanged submission."));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<Map<String, String>> invalidArgument(IllegalArgumentException exception) {
        return ResponseEntity.badRequest().body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Map<String, String>> invalid(MethodArgumentNotValidException exception) {
        return ResponseEntity.badRequest().body(Map.of("message", "Please check the information entered and try again."));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Map<String, String>> other(Exception exception) {
        log.error("Unhandled API error", exception);
        return ResponseEntity.status(500).body(Map.of("message", "We could not complete that request. Please try again."));
    }
}
