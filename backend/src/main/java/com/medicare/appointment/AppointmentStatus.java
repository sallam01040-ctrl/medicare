package com.medicare.appointment;

public enum AppointmentStatus {
    PENDING,
    CONFIRMED,
    REJECTED,
    CANCELLED,
    COMPLETED,
    NO_SHOW;

    public boolean isActive() {
        return this == PENDING || this == CONFIRMED;
    }

    public boolean isTerminal() {
        return !isActive();
    }
}
