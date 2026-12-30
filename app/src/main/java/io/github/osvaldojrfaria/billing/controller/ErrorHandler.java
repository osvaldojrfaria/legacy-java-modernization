package io.github.osvaldojrfaria.billing.controller;

import io.github.osvaldojrfaria.billing.service.NotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@ControllerAdvice
public class ErrorHandler {

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handle(Exception e) {
        if (e instanceof NotFoundException) {
            return error(HttpStatus.NOT_FOUND, e.getMessage());
        } else if (e instanceof IllegalArgumentException) {
            return error(HttpStatus.BAD_REQUEST, e.getMessage());
        } else if (e instanceof IllegalStateException) {
            return error(HttpStatus.CONFLICT, e.getMessage());
        } else if (e instanceof MethodArgumentNotValidException exception) {
            String field = exception.getBindingResult().getFieldErrors().getFirst().getField();
            return error(HttpStatus.BAD_REQUEST, "Invalid field: " + field);
        }
        if (e instanceof MethodArgumentTypeMismatchException mismatch && mismatch.getRequiredType() == LocalDate.class) {
            return error(HttpStatus.BAD_REQUEST, "Invalid date: " + mismatch.getValue());
        }
        e.printStackTrace();
        return error(HttpStatus.INTERNAL_SERVER_ERROR, e.getMessage());
    }

    /** Since Spring 6.1 an unknown path is an exception, and the handler above would answer 500. */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Map<String, Object>> handle(NoResourceFoundException e, HttpServletRequest request) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", new Date());
        body.put("status", HttpStatus.NOT_FOUND.value());
        body.put("error", HttpStatus.NOT_FOUND.getReasonPhrase());
        body.put("path", request.getRequestURI());
        return new ResponseEntity<>(body, HttpStatus.NOT_FOUND);
    }

    private ResponseEntity<Map<String, Object>> error(HttpStatus status, String message) {
        Map<String, Object> body = new LinkedHashMap<String, Object>();
        body.put("timestamp", new Date());
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("message", message);
        return new ResponseEntity<Map<String, Object>>(body, status);
    }
}
