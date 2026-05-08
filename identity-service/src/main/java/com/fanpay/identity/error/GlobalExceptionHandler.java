package com.fanpay.identity.error;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.fanpay.identity.common.exceptions.BusinessException;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {
        private static final String SERVICE_NAME = "identity-service";

        @ExceptionHandler(MethodArgumentNotValidException.class)
        public ResponseEntity<ApiError> handleValidation(
                        MethodArgumentNotValidException ex,
                        HttpServletRequest request) {
                List<FieldValidationError> fieldErrors = ex.getBindingResult()
                                .getFieldErrors()
                                .stream()
                                .map(this::toFieldValidationError)
                                .toList();

                ApiError body = buildError(
                                HttpStatus.BAD_REQUEST,
                                "Validation failed",
                                request,
                                fieldErrors);
                log.info("Validation failed for path={} with {} field error(s)", request.getRequestURI(), fieldErrors.size());

                return ResponseEntity.badRequest().body(body);
        }

        @ExceptionHandler(MissingRequestHeaderException.class)
        public ResponseEntity<ApiError> handleMissingHeader(
                        MissingRequestHeaderException ex,
                        HttpServletRequest request) {
                ApiError body = buildError(
                                HttpStatus.BAD_REQUEST,
                                ex.getMessage(),
                                request, List.of());
                log.info("Missing request header for path={}: {}", request.getRequestURI(), ex.getHeaderName());

                return ResponseEntity.badRequest().body(body);
        }

        @ExceptionHandler(BusinessException.class)
        public ResponseEntity<ApiError> handleBusiness(
                        BusinessException ex,
                        HttpServletRequest request) {
                HttpStatus status = ex.getStatus();

                ApiError body = buildError(
                                status,
                                ex.getMessage() != null ? ex.getMessage() : "Request failed",
                                request,
                                List.of());
                log.info("Business exception handled for path={} status={} message={}", request.getRequestURI(),
                                status.value(), body.message());

                return ResponseEntity.status(status).body(body);
        }

        @ExceptionHandler(Exception.class)
        public ResponseEntity<ApiError> handleGeneric(
                        Exception ex,
                        HttpServletRequest request) {
                ApiError body = buildError(HttpStatus.INTERNAL_SERVER_ERROR,
                                "An unexpected error occurred",
                                request,
                                List.of());
                log.error("Unexpected exception handled for path={}", request.getRequestURI(), ex);

                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
        }

        private FieldValidationError toFieldValidationError(FieldError error) {
                return new FieldValidationError(error.getField(), error.getDefaultMessage());
        }

        private ApiError buildError(HttpStatus status, String message, HttpServletRequest request,
                        List<FieldValidationError> fieldErrors) {
                String requestId = request.getHeader("X-Request-Id");
                if (requestId == null || requestId.isBlank()) {
                        requestId = UUID.randomUUID().toString();
                }

                return new ApiError(
                                java.time.Instant.now(),
                                status.value(),
                                status.getReasonPhrase(),
                                message,
                                request.getRequestURI(),
                                SERVICE_NAME,
                                requestId,
                                fieldErrors);
        }
}
