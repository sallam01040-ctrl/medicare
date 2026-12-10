package com.medicare.common.exception;

import java.util.List;

public class ApiException extends RuntimeException {

    private final ErrorCode errorCode;
    private final Object[] args;
    private final List<FieldErrorDetail> fieldErrors;

    public ApiException(ErrorCode errorCode, Object... args) {
        super(errorCode.name());
        this.errorCode = errorCode;
        this.args = args;
        this.fieldErrors = List.of();
    }

    public ApiException(ErrorCode errorCode, List<FieldErrorDetail> fieldErrors) {
        super(errorCode.name());
        this.errorCode = errorCode;
        this.args = new Object[0];
        this.fieldErrors = fieldErrors;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    public Object[] getArgs() {
        return args;
    }

    public List<FieldErrorDetail> getFieldErrors() {
        return fieldErrors;
    }

    public record FieldErrorDetail(String field, String message) {}
}
