package cn.gekal.spring.template.presentation;

import cn.gekal.spring.template.domain.model.DuplicateEmailException;
import cn.gekal.spring.template.domain.model.InvalidUserException;
import cn.gekal.spring.template.domain.model.UserNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  @ExceptionHandler(AuthorizationDeniedException.class)
  public ResponseEntity<ErrorResponse> handleAuthorizationDeniedException(
      AuthorizationDeniedException ex, HttpServletRequest request) {
    log.error("Authorization denied: ", ex);
    return ErrorResponse.toEntity(HttpStatus.FORBIDDEN, "Access is denied", request);
  }

  @ExceptionHandler({NoHandlerFoundException.class, NoResourceFoundException.class})
  public ResponseEntity<ErrorResponse> handleNotFoundException(
      Exception ex, HttpServletRequest request) {
    log.error("Resource not found: ", ex);
    return ErrorResponse.toEntity(HttpStatus.NOT_FOUND, "Resource not found", request);
  }

  @ExceptionHandler(UserNotFoundException.class)
  public ResponseEntity<ErrorResponse> handleUserNotFoundException(
      UserNotFoundException ex, HttpServletRequest request) {
    log.error("User not found: ", ex);
    return ErrorResponse.toEntity(HttpStatus.NOT_FOUND, "User not found", request);
  }

  @ExceptionHandler(InvalidUserException.class)
  public ResponseEntity<ErrorResponse> handleInvalidUserException(
      InvalidUserException ex, HttpServletRequest request) {
    log.warn("Invalid user: {}", ex.getMessage());
    return ErrorResponse.toEntity(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
  }

  @ExceptionHandler(DuplicateEmailException.class)
  public ResponseEntity<ErrorResponse> handleDuplicateEmailException(
      DuplicateEmailException ex, HttpServletRequest request) {
    log.warn("Duplicate email: {}", ex.getMessage());
    return ErrorResponse.toEntity(HttpStatus.CONFLICT, ex.getMessage(), request);
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<ErrorResponse> handleHttpMessageNotReadableException(
      HttpMessageNotReadableException ex, HttpServletRequest request) {
    // 例外メッセージには入力値や内部のクラス名が含まれるため、レスポンスには出さない
    log.warn("Malformed request body: {}", ex.getMessage());
    return ErrorResponse.toEntity(HttpStatus.BAD_REQUEST, "Malformed request body", request);
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ErrorResponse> handleMethodArgumentNotValidException(
      MethodArgumentNotValidException ex, HttpServletRequest request) {
    List<ErrorResponse.FieldErrorDetail> errors =
        ex.getBindingResult().getFieldErrors().stream()
            .map(error ->
                new ErrorResponse.FieldErrorDetail(error.getField(), error.getDefaultMessage()))
            .toList();

    log.error("Validation error: {}", errors);
    return ErrorResponse.toEntity(HttpStatus.BAD_REQUEST, "Validation failed", request, errors);
  }

  @ExceptionHandler(HandlerMethodValidationException.class)
  public ResponseEntity<ErrorResponse> handleHandlerMethodValidationException(
      HandlerMethodValidationException ex, HttpServletRequest request) {
    List<ErrorResponse.FieldErrorDetail> errors =
        ex.getAllErrors().stream()
            .map(error -> {
              if (error instanceof FieldError fieldError) {
                return new ErrorResponse.FieldErrorDetail(
                    fieldError.getField(), fieldError.getDefaultMessage());
              }
              return new ErrorResponse.FieldErrorDetail(null, error.getDefaultMessage());
            })
            .toList();

    log.error("Validation error: {}", errors);
    return ErrorResponse.toEntity(HttpStatus.BAD_REQUEST, "Validation failed", request, errors);
  }

  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  public ResponseEntity<ErrorResponse> handleMethodArgumentTypeMismatchException(
      MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
    assert ex.getRequiredType() != null;
    String message =
        "Parameter value is invalid for type '%s'".formatted(ex.getRequiredType().getSimpleName());
    log.error("Type mismatch error for parameter '{}': {}", ex.getName(), message);
    return ErrorResponse.toEntity(HttpStatus.BAD_REQUEST, message, request);
  }

  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<ErrorResponse> handleIllegalArgumentException(
      IllegalArgumentException ex, HttpServletRequest request) {
    return ErrorResponse.toEntity(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ErrorResponse> handleGenericException(
      Exception ex, HttpServletRequest request) {
    // 405 や 415 など、Spring MVC の例外が持つステータスとヘッダー（Allow など）を引き継ぐ
    if (ex instanceof org.springframework.web.ErrorResponse springError
        && springError.getStatusCode().is4xxClientError()) {
      log.warn("Request rejected: {}", ex.getMessage());
      HttpStatus status = HttpStatus.valueOf(springError.getStatusCode().value());
      return ResponseEntity.status(status)
          .headers(springError.getHeaders())
          .body(ErrorResponse.of(status, springError.getBody().getDetail(), request));
    }

    log.error("An unexpected error occurred: ", ex);
    return ErrorResponse.toEntity(
        HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred", request);
  }
}
