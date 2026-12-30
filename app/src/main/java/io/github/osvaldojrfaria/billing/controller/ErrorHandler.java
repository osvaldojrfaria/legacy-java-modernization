package io.github.osvaldojrfaria.billing.controller;

import io.github.osvaldojrfaria.billing.service.NotFoundException;
import io.github.osvaldojrfaria.billing.service.RatesUnavailableException;
import java.time.Instant;
import java.time.LocalDate;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Errors as RFC 9457 problem details, which also carry the fields that clients already read. */
@RestControllerAdvice
class ErrorHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler
    ResponseEntity<Object> handle(RuntimeException e, WebRequest request) {
        return switch (e) {
            case NotFoundException _ -> error(e, HttpStatus.NOT_FOUND, e.getMessage(), request);
            case IllegalArgumentException _ -> error(e, HttpStatus.BAD_REQUEST, e.getMessage(), request);
            case IllegalStateException _ -> error(e, HttpStatus.CONFLICT, e.getMessage(), request);
            case RatesUnavailableException _ -> {
                logger.warn(e.getMessage(), e);
                yield error(e, HttpStatus.BAD_GATEWAY, e.getMessage(), request);
            }
            default -> {
                // The log gets the cause; the client only learns that it failed.
                logger.error("Request failed", e);
                yield error(e, HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong", request);
            }
        };
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        var field = e.getBindingResult().getFieldErrors().getFirst().getField();
        return error(e, HttpStatus.BAD_REQUEST, "Invalid field: " + field, request);
    }

    @Override
    protected ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        var what = e.getRequiredType() == LocalDate.class ? "Invalid date: " : "Invalid value: ";
        return error(e, HttpStatus.BAD_REQUEST, what + e.getValue(), request);
    }

    private ResponseEntity<Object> error(Exception e, HttpStatus status, String message, WebRequest request) {
        var problem = ProblemDetail.forStatusAndDetail(status, message);
        return handleExceptionInternal(e, problem, new HttpHeaders(), status, request);
    }

    /** Every error leaves through here, Spring's own included. */
    @Override
    protected ResponseEntity<Object> createResponseEntity(
            Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (body instanceof ProblemDetail problem) {
            problem.setProperty("timestamp", Instant.now());
            problem.setProperty("error", problem.getTitle());
            problem.setProperty("message", problem.getDetail());
            problem.setProperty("path", ((ServletWebRequest) request).getRequest().getRequestURI());
        }
        return super.createResponseEntity(body, headers, status, request);
    }
}
