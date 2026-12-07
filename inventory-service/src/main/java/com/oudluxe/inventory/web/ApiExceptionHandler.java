package com.oudluxe.inventory.web;

import com.oudluxe.inventory.domain.InvalidQuantityException;
import com.oudluxe.inventory.domain.UnknownSkuException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> validation(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .sorted()
                .collect(Collectors.joining("; "));
        return error(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", message);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> unreadable(HttpMessageNotReadableException e) {
        return error(HttpStatus.BAD_REQUEST, "MALFORMED_REQUEST", "Request body is missing or malformed");
    }

    @ExceptionHandler(InvalidQuantityException.class)
    public ResponseEntity<ApiError> invalidQuantity(InvalidQuantityException e) {
        return error(HttpStatus.BAD_REQUEST, "INVALID_QUANTITY", e.getMessage());
    }

    @ExceptionHandler(UnknownSkuException.class)
    public ResponseEntity<ApiError> unknownSku(UnknownSkuException e) {
        return error(HttpStatus.NOT_FOUND, "SKU_NOT_FOUND", e.getMessage());
    }

    private ResponseEntity<ApiError> error(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).body(new ApiError(code, message));
    }
}
