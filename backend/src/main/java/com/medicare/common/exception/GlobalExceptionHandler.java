package com.medicare.common.exception;

import com.medicare.common.web.RequestIdFilter;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.sql.SQLException;
import java.util.List;
import java.util.Locale;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private final MessageSource messageSource;

    public GlobalExceptionHandler(MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    @ExceptionHandler(ApiException.class)
    public ProblemDetail handleApiException(ApiException ex) {
        ErrorCode code = ex.getErrorCode();
        String message = resolve(code.getMessageKey(), ex.getArgs());
        return buildProblem(code.getStatus(), code.name(), message, ex.getFieldErrors());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
        List<ApiException.FieldErrorDetail> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> new ApiException.FieldErrorDetail(fe.getField(), resolveFieldError(fe)))
                .toList();
        String detail = resolve(ErrorCode.VALIDATION_ERROR.getMessageKey());
        return buildProblem(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_ERROR.name(), detail, errors);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ProblemDetail handleConstraintViolation(ConstraintViolationException ex) {
        List<ApiException.FieldErrorDetail> errors = ex.getConstraintViolations().stream()
                .map(cv -> new ApiException.FieldErrorDetail(cv.getPropertyPath().toString(), cv.getMessage()))
                .toList();
        String detail = resolve(ErrorCode.VALIDATION_ERROR.getMessageKey());
        return buildProblem(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_ERROR.name(), detail, errors);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleNotReadable(HttpMessageNotReadableException ex) {
        return buildProblem(HttpStatus.BAD_REQUEST, ErrorCode.MALFORMED_JSON.name(),
                resolve(ErrorCode.MALFORMED_JSON.getMessageKey()), List.of());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        List<ApiException.FieldErrorDetail> errors = List.of(
                new ApiException.FieldErrorDetail(ex.getName(), resolve(ErrorCode.VALIDATION_ERROR.getMessageKey()))
        );
        return buildProblem(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_ERROR.name(),
                resolve(ErrorCode.VALIDATION_ERROR.getMessageKey()), errors);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ProblemDetail handleMaxUpload(MaxUploadSizeExceededException ex) {
        return buildProblem(HttpStatus.BAD_REQUEST, ErrorCode.INVALID_FILE.name(),
                resolve(ErrorCode.INVALID_FILE.getMessageKey()), List.of());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataIntegrity(DataIntegrityViolationException ex) {
        ErrorCode mapped = mapDataIntegrityError(ex);
        return buildProblem(mapped.getStatus(), mapped.name(), resolve(mapped.getMessageKey()), List.of());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ProblemDetail handleNotFound(NoResourceFoundException ex) {
        return buildProblem(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND.name(),
                resolve(ErrorCode.NOT_FOUND.getMessageKey()), List.of());
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ProblemDetail handleMethodNotAllowed(HttpRequestMethodNotSupportedException ex) {
        return buildProblem(HttpStatus.METHOD_NOT_ALLOWED, ErrorCode.METHOD_NOT_ALLOWED.name(),
                resolve(ErrorCode.METHOD_NOT_ALLOWED.getMessageKey()), List.of());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleAccessDenied(AccessDeniedException ex) {
        return buildProblem(HttpStatus.FORBIDDEN, ErrorCode.FORBIDDEN.name(),
                resolve(ErrorCode.FORBIDDEN.getMessageKey()), List.of());
    }

    @ExceptionHandler(AuthenticationException.class)
    public ProblemDetail handleAuthentication(AuthenticationException ex) {
        return buildProblem(HttpStatus.UNAUTHORIZED, ErrorCode.UNAUTHORIZED.name(),
                resolve(ErrorCode.UNAUTHORIZED.getMessageKey()), List.of());
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleGeneric(Exception ex) {
        log.error("Unhandled exception [requestId={}]", MDC.get(RequestIdFilter.MDC_KEY), ex);
        return buildProblem(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCode.INTERNAL_ERROR.name(),
                resolve(ErrorCode.INTERNAL_ERROR.getMessageKey()), List.of());
    }

    public ProblemDetail buildProblem(HttpStatus status, String code, String detail,
                                      List<ApiException.FieldErrorDetail> errors) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setTitle(status.getReasonPhrase());
        pd.setProperty("code", code);
        pd.setProperty("errors", errors != null ? errors : List.of());
        String requestId = MDC.get(RequestIdFilter.MDC_KEY);
        if (requestId != null) {
            pd.setProperty("requestId", requestId);
        }
        return pd;
    }

    private ErrorCode mapDataIntegrityError(DataIntegrityViolationException ex) {
        Throwable cur = ex;
        while (cur != null) {
            if (cur instanceof SQLException sqlEx) {
                String state = sqlEx.getSQLState();
                String msg = sqlEx.getMessage() != null ? sqlEx.getMessage() : "";
                if ("23P01".equals(state)) {
                    if (msg.contains("appointments_no_patient_overlap")) {
                        return ErrorCode.PATIENT_TIME_CONFLICT;
                    }
                    return ErrorCode.SLOT_UNAVAILABLE;
                }
                if ("23505".equals(state)) {
                    if (msg.contains("uq_users_email_lower")) {
                        return ErrorCode.EMAIL_EXISTS;
                    }
                    if (msg.contains("license_number")) {
                        return ErrorCode.LICENSE_EXISTS;
                    }
                    if (msg.contains("specialties")) {
                        return ErrorCode.SPECIALTY_EXISTS;
                    }
                    if (msg.contains("reviews")) {
                        return ErrorCode.REVIEW_NOT_ALLOWED;
                    }
                }
                if ("23503".equals(state) && msg.contains("specialty")) {
                    return ErrorCode.SPECIALTY_IN_USE;
                }
            }
            cur = cur.getCause();
        }
        return ErrorCode.CONFLICT;
    }

    private String resolveFieldError(FieldError fe) {
        Locale locale = LocaleContextHolder.getLocale();
        return messageSource.getMessage(fe, locale);
    }

    private String resolve(String key, Object... args) {
        Locale locale = LocaleContextHolder.getLocale();
        return messageSource.getMessage(key, args, key, locale);
    }
}
