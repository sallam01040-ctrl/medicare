package com.medicare.patient;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "patient_medications")
public class PatientMedication {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "patient_id", nullable = false)
    private UUID patientId;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "dosage", nullable = false, length = 100)
    private String dosage;

    @Column(name = "frequency", nullable = false, length = 100)
    private String frequency;

    @Enumerated(EnumType.STRING)
    @Column(name = "route", nullable = false, length = 20)
    private MedicationRoute route;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "notes", columnDefinition = "text")
    private String notes;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    protected PatientMedication() {}

    public PatientMedication(UUID patientId, String name, String dosage, String frequency, MedicationRoute route,
                             LocalDate startDate, LocalDate endDate, String notes, boolean active, Instant now) {
        this.patientId = patientId;
        this.name = name.trim();
        this.dosage = dosage.trim();
        this.frequency = frequency.trim();
        this.route = route;
        this.startDate = startDate;
        this.endDate = endDate;
        this.notes = notes;
        this.active = active;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public UUID getId() { return id; }
    public UUID getPatientId() { return patientId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name.trim(); }
    public String getDosage() { return dosage; }
    public void setDosage(String dosage) { this.dosage = dosage.trim(); }
    public String getFrequency() { return frequency; }
    public void setFrequency(String frequency) { this.frequency = frequency.trim(); }
    public MedicationRoute getRoute() { return route; }
    public void setRoute(MedicationRoute route) { this.route = route; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void touch(Instant now) { this.updatedAt = now; }
}
