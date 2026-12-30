package io.github.osvaldojrfaria.billing.controller;

import io.github.osvaldojrfaria.billing.service.NotFoundException;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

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
        } else if (e instanceof MethodArgumentNotValidException) {
            String field = ((MethodArgumentNotValidException) e).getBindingResult().getFieldErrors().get(0).getField();
            return error(HttpStatus.BAD_REQUEST, "Invalid field: " + field);
        }
        e.printStackTrace();
        return error(HttpStatus.INTERNAL_SERVER_ERROR, e.getMessage());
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
