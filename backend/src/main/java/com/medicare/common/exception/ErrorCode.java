package com.medicare.common.exception;

import org.springframework.http.HttpStatus;

public enum ErrorCode {
    VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "error.validation.detail"),
    NOT_FOUND(HttpStatus.NOT_FOUND, "error.not_found"),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "error.unauthorized"),
    FORBIDDEN(HttpStatus.FORBIDDEN, "error.forbidden"),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "error.invalid_credentials"),
    ACCOUNT_LOCKED(HttpStatus.LOCKED, "error.account_locked"),
    ACCOUNT_DISABLED(HttpStatus.UNAUTHORIZED, "error.account_disabled"),
    EMAIL_EXISTS(HttpStatus.CONFLICT, "error.email_exists"),
    LICENSE_EXISTS(HttpStatus.CONFLICT, "error.license_exists"),
    INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "error.invalid_refresh_token"),
    INVALID_RESET_TOKEN(HttpStatus.BAD_REQUEST, "error.invalid_reset_token"),
    WEAK_PASSWORD(HttpStatus.BAD_REQUEST, "error.weak_password"),
    WRONG_CURRENT_PASSWORD(HttpStatus.BAD_REQUEST, "error.wrong_current_password"),
    DOCTOR_NOT_APPROVED(HttpStatus.FORBIDDEN, "error.doctor_not_approved"),
    SLOT_UNAVAILABLE(HttpStatus.CONFLICT, "error.slot_unavailable"),
    PATIENT_TIME_CONFLICT(HttpStatus.CONFLICT, "error.patient_time_conflict"),
    INVALID_STATUS_TRANSITION(HttpStatus.CONFLICT, "error.invalid_status_transition"),
    CANCELLATION_CUTOFF_PASSED(HttpStatus.CONFLICT, "error.cancellation_cutoff"),
    APPOINTMENT_NOT_STARTED(HttpStatus.CONFLICT, "error.appointment_not_started"),
    REVIEW_NOT_ALLOWED(HttpStatus.CONFLICT, "error.review_not_allowed"),
    SPECIALTY_IN_USE(HttpStatus.CONFLICT, "error.specialty_in_use"),
    SPECIALTY_EXISTS(HttpStatus.CONFLICT, "error.specialty_exists"),
    CANNOT_DEACTIVATE_SELF(HttpStatus.CONFLICT, "error.cannot_deactivate_self"),
    CANNOT_DEACTIVATE_LAST_ADMIN(HttpStatus.CONFLICT, "error.cannot_deactivate_last_admin"),
    SCHEDULE_OVERLAP(HttpStatus.BAD_REQUEST, "error.schedule_overlap"),
    INVALID_FILE(HttpStatus.BAD_REQUEST, "error.invalid_file"),
    CONFLICT(HttpStatus.CONFLICT, "error.conflict"),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "error.method_not_allowed"),
    MALFORMED_JSON(HttpStatus.BAD_REQUEST, "error.malformed_json"),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "error.internal");

    private final HttpStatus status;
    private final String messageKey;

    ErrorCode(HttpStatus status, String messageKey) {
        this.status = status;
        this.messageKey = messageKey;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getMessageKey() {
        return messageKey;
    }
}
