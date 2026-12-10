package com.medicare.clinical;

import com.medicare.patient.MedicationRoute;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "prescription_items")
public class PrescriptionItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "prescription_id", nullable = false)
    private Prescription prescription;

    @Column(name = "medication_name", nullable = false, length = 150)
    private String medicationName;

    @Column(name = "dosage", nullable = false, length = 100)
    private String dosage;

    @Column(name = "frequency", nullable = false, length = 100)
    private String frequency;

    @Enumerated(EnumType.STRING)
    @Column(name = "route", nullable = false, length = 20)
    private MedicationRoute route;

    @Column(name = "duration_days")
    private Integer durationDays;

    @Column(name = "instructions", columnDefinition = "text")
    private String instructions;

    @Column(name = "position", nullable = false)
    private int position;

    protected PrescriptionItem() {}

    public PrescriptionItem(Prescription prescription, String medicationName, String dosage, String frequency,
                            MedicationRoute route, Integer durationDays, String instructions, int position) {
        this.prescription = prescription;
        this.medicationName = medicationName.trim();
        this.dosage = dosage.trim();
        this.frequency = frequency.trim();
        this.route = route;
        this.durationDays = durationDays;
        this.instructions = instructions;
        this.position = position;
    }

    public UUID getId() { return id; }
    public Prescription getPrescription() { return prescription; }
    public String getMedicationName() { return medicationName; }
    public String getDosage() { return dosage; }
    public String getFrequency() { return frequency; }
    public MedicationRoute getRoute() { return route; }
    public Integer getDurationDays() { return durationDays; }
    public String getInstructions() { return instructions; }
    public int getPosition() { return position; }
}
