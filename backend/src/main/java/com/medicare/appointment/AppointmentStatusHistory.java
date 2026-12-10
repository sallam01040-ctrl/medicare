package com.medicare.appointment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "appointment_status_history")
public class AppointmentStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "appointment_id", nullable = false)
    private UUID appointmentId;

    @Column(name = "from_status", length = 20)
    private String fromStatus;

    @Column(name = "to_status", nullable = false, length = 20)
    private String toStatus;

    @Column(name = "changed_by")
    private UUID changedBy;

    @Column(name = "reason", length = 500)
    private String reason;

    @Column(name = "old_start_at")
    private Instant oldStartAt;

    @Column(name = "new_start_at")
    private Instant newStartAt;

    @Column(name = "changed_at", nullable = false)
    private Instant changedAt;

    protected AppointmentStatusHistory() {}

    public AppointmentStatusHistory(UUID appointmentId, String fromStatus, String toStatus, UUID changedBy,
                                    String reason, Instant oldStartAt, Instant newStartAt, Instant changedAt) {
        this.appointmentId = appointmentId;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.changedBy = changedBy;
        this.reason = reason;
        this.oldStartAt = oldStartAt;
        this.newStartAt = newStartAt;
        this.changedAt = changedAt;
    }

    public UUID getId() { return id; }
    public UUID getAppointmentId() { return appointmentId; }
    public String getFromStatus() { return fromStatus; }
    public String getToStatus() { return toStatus; }
    public UUID getChangedBy() { return changedBy; }
    public String getReason() { return reason; }
    public Instant getOldStartAt() { return oldStartAt; }
    public Instant getNewStartAt() { return newStartAt; }
    public Instant getChangedAt() { return changedAt; }
}
