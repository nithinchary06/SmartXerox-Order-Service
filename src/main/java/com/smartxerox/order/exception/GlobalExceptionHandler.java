package com.smartxerox.order.exception;

import com.smartxerox.order.client.ExternalServiceException;
import com.smartxerox.order.service.InvalidOrderException;
import com.smartxerox.order.service.OrderAccessException;
import com.smartxerox.order.service.OrderConflictException;
import com.smartxerox.order.service.OrderNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import java.time.Instant;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(OrderNotFoundException.class)
    ResponseEntity<ApiError> notFound(Exception e) { return error(HttpStatus.NOT_FOUND, e.getMessage()); }
    @ExceptionHandler(OrderAccessException.class)
    ResponseEntity<ApiError> unauthorized(Exception e) { return error(HttpStatus.UNAUTHORIZED, e.getMessage()); }
    @ExceptionHandler(OrderConflictException.class)
    ResponseEntity<ApiError> conflict(Exception e) { return error(HttpStatus.CONFLICT, e.getMessage()); }
    @ExceptionHandler(InvalidOrderException.class)
    ResponseEntity<ApiError> invalidOrder(Exception e) { return error(HttpStatus.UNPROCESSABLE_ENTITY, e.getMessage()); }
    @ExceptionHandler(ExternalServiceException.class)
    ResponseEntity<ApiError> external(Exception e) { return error(HttpStatus.BAD_GATEWAY, "A dependent service failed. Please retry."); }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> validation(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream().map(x -> x.getField() + ": " + x.getDefaultMessage()).collect(Collectors.joining("; "));
        return error(HttpStatus.BAD_REQUEST, message);
    }
    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> unexpected(Exception e) { return error(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected server error"); }
    private ResponseEntity<ApiError> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new ApiError(Instant.now(), status.value(), status.getReasonPhrase(), message));
    }
}
