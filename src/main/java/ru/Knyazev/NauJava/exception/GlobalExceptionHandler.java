package ru.Knyazev.NauJava.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageConversionException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import ru.Knyazev.NauJava.dto.response.ApiErrorResponse;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleNotFound(NotFoundException exception, HttpServletRequest request) {
        log.warn("NotFound: {} | path={}", exception.getMessage(), request.getRequestURI());
        return buildResponse(HttpStatus.NOT_FOUND, exception.getMessage(), request);
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ApiErrorResponse> handleConflict(ConflictException exception, HttpServletRequest request) {
        log.warn("Conflict: {} | path={}", exception.getMessage(), request.getRequestURI());
        return buildResponse(HttpStatus.CONFLICT, exception.getMessage(), request);
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<ApiErrorResponse> handleForbidden(ForbiddenException exception, HttpServletRequest request) {
        log.warn("Forbidden: {} | path={}", exception.getMessage(), request.getRequestURI());
        return buildResponse(HttpStatus.FORBIDDEN, exception.getMessage(), request);
    }

    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<ApiErrorResponse> handleValidationException(ValidationException exception, HttpServletRequest request) {
        log.warn("Validation error: {} | path={}", exception.getMessage(), request.getRequestURI());
        return buildResponse(HttpStatus.BAD_REQUEST, exception.getMessage(), request);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ApiErrorResponse> handleMethodValidation(HandlerMethodValidationException exception,
                                                                   HttpServletRequest request) {
        String message = exception.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream()
                        .map(error -> result.getMethodParameter().getParameterName()
                                + ": " + error.getDefaultMessage()))
                .collect(Collectors.joining(", "));

        if (message.isBlank()) {
            message = "Ошибка валидации параметров запроса";
        }

        log.warn("Method validation failed: {} | path={}", message, request.getRequestURI());
        return buildResponse(HttpStatus.BAD_REQUEST, message, request);
    }

    @ExceptionHandler(TypeMismatchException.class)
    public ResponseEntity<ApiErrorResponse> handleTypeMismatch(TypeMismatchException exception,
                                                               HttpServletRequest request) {
        log.warn("Type mismatch: {} | path={}", exception.getMessage(), request.getRequestURI());
        return buildResponse(HttpStatus.BAD_REQUEST, "Некорректное значение параметра", request);
    }

    @ExceptionHandler(HttpMessageConversionException.class)
    public ResponseEntity<ApiErrorResponse> handleMessageConversion(HttpMessageConversionException exception,
                                                                    HttpServletRequest request) {
        log.warn("Unreadable request body: {} | path={}", exception.getMessage(), request.getRequestURI());
        return buildResponse(HttpStatus.BAD_REQUEST, "Некорректный формат запроса", request);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleConstraintViolation(ConstraintViolationException exception,
                                                                      HttpServletRequest request) {
        log.warn("Constraint violation: {} | path={}", exception.getMessage(), request.getRequestURI());
        return buildResponse(HttpStatus.BAD_REQUEST, "Ошибка валидации", request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpected(Exception exception, HttpServletRequest request) {
        HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;
        String message = "Внутренняя ошибка сервера";

        if (exception instanceof ErrorResponse errorResponse) {
            status = HttpStatus.valueOf(errorResponse.getStatusCode().value());

            if (status.is5xxServerError()) {
                message = "Внутренняя ошибка сервера";
            } else {
                message = errorResponse.getBody() != null && errorResponse.getBody().getDetail() != null
                        ? errorResponse.getBody().getDetail()
                        : status.getReasonPhrase();
            }
        }

        if (status.is5xxServerError()) {
            log.error("Unexpected error | path={}", request.getRequestURI(), exception);
        } else {
            log.warn("Request error: {} | path={}", exception.getMessage(), request.getRequestURI());
        }

        return buildResponse(status, message, request);
    }

    private ResponseEntity<ApiErrorResponse> buildResponse(HttpStatus status, String message,
                                                           HttpServletRequest request) {
        ApiErrorResponse body = ApiErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(status.value())
                .error(status.getReasonPhrase())
                .message(message)
                .path(request.getRequestURI())
                .build();

        return ResponseEntity.status(status).body(body);
    }
}
