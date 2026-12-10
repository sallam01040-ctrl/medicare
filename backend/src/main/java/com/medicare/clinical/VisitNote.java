package com.medicare.clinical;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "visit_notes")
public class VisitNote {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "appointment_id", nullable = false, unique = true)
    private UUID appointmentId;

    @Column(name = "doctor_id", nullable = false)
    private UUID doctorId;

    @Column(name = "patient_id", nullable = false)
    private UUID patientId;

    @Column(name = "chief_complaint", nullable = false, columnDefinition = "text")
    private String chiefComplaint;

    @Column(name = "examination", columnDefinition = "text")
    private String examination;

    @Column(name = "assessment", nullable = false, columnDefinition = "text")
    private String assessment;

    @Column(name = "plan", nullable = false, columnDefinition = "text")
    private String plan;

    @Column(name = "diagnosis", length = 300)
    private String diagnosis;

    @Column(name = "vitals_bp", length = 30)
    private String vitalsBp;

    @Column(name = "vitals_heart_rate")
    private Integer vitalsHeartRate;

    @Column(name = "vitals_temperature_c", precision = 4, scale = 1)
    private BigDecimal vitalsTemperatureC;

    @Column(name = "follow_up_date")
    private LocalDate followUpDate;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    protected VisitNote() {}

    public VisitNote(UUID appointmentId, UUID doctorId, UUID patientId, String chiefComplaint,
                     String examination, String assessment, String plan, Instant now) {
        this.appointmentId = appointmentId;
        this.doctorId = doctorId;
        this.patientId = patientId;
        this.chiefComplaint = chiefComplaint;
        this.examination = examination;
        this.assessment = assessment;
        this.plan = plan;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public UUID getId() { return id; }
    public UUID getAppointmentId() { return appointmentId; }
    public UUID getDoctorId() { return doctorId; }
    public UUID getPatientId() { return patientId; }
    public String getChiefComplaint() { return chiefComplaint; }
    public void setChiefComplaint(String chiefComplaint) { this.chiefComplaint = chiefComplaint; }
    public String getExamination() { return examination; }
    public void setExamination(String examination) { this.examination = examination; }
    public String getAssessment() { return assessment; }
    public void setAssessment(String assessment) { this.assessment = assessment; }
    public String getPlan() { return plan; }
    public void setPlan(String plan) { this.plan = plan; }
    public String getDiagnosis() { return diagnosis; }
    public void setDiagnosis(String diagnosis) { this.diagnosis = diagnosis; }
    public String getVitalsBp() { return vitalsBp; }
    public void setVitalsBp(String vitalsBp) { this.vitalsBp = vitalsBp; }
    public Integer getVitalsHeartRate() { return vitalsHeartRate; }
    public void setVitalsHeartRate(Integer vitalsHeartRate) { this.vitalsHeartRate = vitalsHeartRate; }
    public BigDecimal getVitalsTemperatureC() { return vitalsTemperatureC; }
    public void setVitalsTemperatureC(BigDecimal vitalsTemperatureC) { this.vitalsTemperatureC = vitalsTemperatureC; }
    public LocalDate getFollowUpDate() { return followUpDate; }
    public void setFollowUpDate(LocalDate followUpDate) { this.followUpDate = followUpDate; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void touch(Instant now) { this.updatedAt = now; }
}
