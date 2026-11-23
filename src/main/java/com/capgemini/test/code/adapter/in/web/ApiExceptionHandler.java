package com.capgemini.test.code.adapter.in.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.capgemini.test.code.domain.exception.ExternalServiceException;
import com.capgemini.test.code.domain.exception.RoomNotFoundException;
import com.capgemini.test.code.domain.exception.UserNotFoundException;
import com.capgemini.test.code.domain.exception.ValidationException;

@RestControllerAdvice
public class ApiExceptionHandler {
  private static final Logger LOGGER = LoggerFactory.getLogger(ApiExceptionHandler.class);

  @ExceptionHandler(ValidationException.class)
  public ResponseEntity<ApiError> handleValidation(ValidationException exception) {
    LOGGER.info("Request validation failed: field={}", exception.getField());
    return ResponseEntity.status(HttpStatus.CONFLICT)
        .body(new ApiError(HttpStatus.CONFLICT.value(), "error validation " + exception.getField()));
  }

  @ExceptionHandler({UserNotFoundException.class, RoomNotFoundException.class})
  public ResponseEntity<ApiError> handleNotFound(RuntimeException exception) {
    LOGGER.info("Request resource not found: type={}", exception.getClass().getSimpleName());
    return ResponseEntity.status(HttpStatus.NOT_FOUND)
        .body(new ApiError(HttpStatus.NOT_FOUND.value(), exception.getMessage()));
  }

  @ExceptionHandler(ExternalServiceException.class)
  public ResponseEntity<ApiError> handleExternalService(ExternalServiceException exception) {
    LOGGER.error("External service request failed", exception);
    return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
        .body(new ApiError(HttpStatus.BAD_GATEWAY.value(), "external service unavailable"));
  }
}
