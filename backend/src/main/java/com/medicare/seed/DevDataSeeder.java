package com.medicare.seed;

import com.medicare.appointment.Appointment;
import com.medicare.appointment.AppointmentRepository;
import com.medicare.appointment.AppointmentStatus;
import com.medicare.appointment.AppointmentStatusHistory;
import com.medicare.appointment.AppointmentStatusHistoryRepository;
import com.medicare.clinical.Prescription;
import com.medicare.clinical.PrescriptionItem;
import com.medicare.clinical.PrescriptionRepository;
import com.medicare.clinical.VisitNote;
import com.medicare.clinical.VisitNoteRepository;
import com.medicare.config.MedicareProperties;
import com.medicare.doctor.ApprovalStatus;
import com.medicare.doctor.Doctor;
import com.medicare.doctor.DoctorRepository;
import com.medicare.doctor.DoctorSchedule;
import com.medicare.doctor.DoctorScheduleRepository;
import com.medicare.notification.NotificationService;
import com.medicare.notification.NotificationType;
import com.medicare.patient.AllergySeverity;
import com.medicare.patient.BloodType;
import com.medicare.patient.ConditionStatus;
import com.medicare.patient.Gender;
import com.medicare.patient.MedicalCondition;
import com.medicare.patient.MedicalConditionRepository;
import com.medicare.patient.MedicationRoute;
import com.medicare.patient.Patient;
import com.medicare.patient.PatientAllergy;
import com.medicare.patient.PatientAllergyRepository;
import com.medicare.patient.PatientMedication;
import com.medicare.patient.PatientMedicationRepository;
import com.medicare.patient.PatientRepository;
import com.medicare.review.Review;
import com.medicare.review.ReviewRepository;
import com.medicare.specialty.Specialty;
import com.medicare.specialty.SpecialtyRepository;
import com.medicare.user.Role;
import com.medicare.user.User;
import com.medicare.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
@Profile({"dev", "demo"})
@ConditionalOnProperty(name = "medicare.seed.enabled", havingValue = "true")
@Order(20)
public class DevDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DevDataSeeder.class);

    private final UserRepository userRepository;
    private final SpecialtyRepository specialtyRepository;
    private final DoctorRepository doctorRepository;
    private final DoctorScheduleRepository scheduleRepository;
    private final PatientRepository patientRepository;
    private final MedicalConditionRepository conditionRepository;
    private final PatientAllergyRepository allergyRepository;
    private final PatientMedicationRepository medicationRepository;
    private final AppointmentRepository appointmentRepository;
    private final AppointmentStatusHistoryRepository historyRepository;
    private final VisitNoteRepository visitNoteRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final ReviewRepository reviewRepository;
    private final NotificationService notificationService;
    private final PasswordEncoder passwordEncoder;
    private final MedicareProperties properties;
    private final Clock clock;

    public DevDataSeeder(UserRepository userRepository,
                         SpecialtyRepository specialtyRepository,
                         DoctorRepository doctorRepository,
                         DoctorScheduleRepository scheduleRepository,
                         PatientRepository patientRepository,
                         MedicalConditionRepository conditionRepository,
                         PatientAllergyRepository allergyRepository,
                         PatientMedicationRepository medicationRepository,
                         AppointmentRepository appointmentRepository,
                         AppointmentStatusHistoryRepository historyRepository,
                         VisitNoteRepository visitNoteRepository,
                         PrescriptionRepository prescriptionRepository,
                         ReviewRepository reviewRepository,
                         NotificationService notificationService,
                         PasswordEncoder passwordEncoder,
                         MedicareProperties properties,
                         Clock clock) {
        this.userRepository = userRepository;
        this.specialtyRepository = specialtyRepository;
        this.doctorRepository = doctorRepository;
        this.scheduleRepository = scheduleRepository;
        this.patientRepository = patientRepository;
        this.conditionRepository = conditionRepository;
        this.allergyRepository = allergyRepository;
        this.medicationRepository = medicationRepository;
        this.appointmentRepository = appointmentRepository;
        this.historyRepository = historyRepository;
        this.visitNoteRepository = visitNoteRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.reviewRepository = reviewRepository;
        this.notificationService = notificationService;
        this.passwordEncoder = passwordEncoder;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (specialtyRepository.count() > 0 && doctorRepository.count() > 0) {
            return;
        }

        String rawPassword = properties.seed() != null && properties.seed().demoPassword() != null
                && !properties.seed().demoPassword().isBlank()
                ? properties.seed().demoPassword()
                : "MediCare2026!";
        String encodedPassword = passwordEncoder.encode(rawPassword);
        Instant now = clock.instant();

        // 1. Seed Dev Admin if none exists
        User admin = userRepository.findByEmailIgnoreCase("admin@medicare.local").orElse(null);
        if (admin == null && userRepository.countByRole(Role.ADMIN) == 0) {
            admin = userRepository.save(new User(
                    "admin@medicare.local",
                    encodedPassword,
                    Role.ADMIN,
                    "MediCare Operations Admin",
                    "+201000000001",
                    "en",
                    now
            ));
        }

        // 2. Seed Bilingual Specialties
        Specialty cardiology = saveSpecialty("Cardiology", "أمراض القلب",
                "Heart and cardiovascular diagnosis, hypertension, and preventive cardiac care.",
                "تشخيص وعلاج أمراض القلب والأوعية الدموية وارتفاع ضغط الدم.", now);
        Specialty dermatology = saveSpecialty("Dermatology", "الأمراض الجلدية",
                "Skin, hair, and nail clinical dermatology and allergy consultations.",
                "استشارات وعلاج أمراض الجلد والشعر والأظافر والحساسية الجلدية.", now);
        Specialty pediatrics = saveSpecialty("Pediatrics", "طب الأطفال",
                "Comprehensive infant, child, and adolescent medical care.",
                "الرعاية الطبية الشاملة للرضع والأطفال والمراهقين.", now);
        Specialty orthopedics = saveSpecialty("Orthopedics", "جراحة العظام",
                "Musculoskeletal, joint, spine, and sports injury management.",
                "تشخيص وعلاج إصابات العظام والمفاصل والعمود الفقري والطب الرياضي.", now);
        Specialty neurology = saveSpecialty("Neurology", "طب الأعصاب",
                "Migraine, epilepsy, stroke follow-up, and peripheral nerve care.",
                "علاج الصداع النصفي والصرع ومتابعة السكتات الدماغية والأعصاب الطرفية.", now);
        Specialty internalMed = saveSpecialty("Internal Medicine", "الطب الباطني",
                "Diabetes, metabolic care, preventive screenings, and adult chronic disease management.",
                "إدارة مرض السكري والأمراض المزمنة للبالغين والفحوصات الوقائية.", now);
        saveSpecialty("Ophthalmology", "طب العيون",
                "Vision evaluation, glaucoma screening, and retinal care.",
                "فحص النظر ومتابعة الجلوكوما وأمراض الشبكية.", now);
        saveSpecialty("Psychiatry", "الطب النفسي",
                "Mental wellness, anxiety, mood disorders, and sleep medicine.",
                "الصحة النفسية واضطرابات القلق والمزاج وطب النوم.", now);

        // 3. Seed Doctors (6 Approved + 1 Pending)
        Doctor drKarim = createDoctor("doctor@medicare.local", encodedPassword, "Dr. Karim El-Sayed",
                "+201011112201", "ar", cardiology, "EG-CARD-4410",
                "Consultant cardiologist specializing in preventive cardiology, echocardiography, and hypertension management.",
                14, new BigDecimal("650.00"), "Nile Heart Clinic", "42 Tahrir St, Dokki, Giza",
                ApprovalStatus.APPROVED, admin != null ? admin.getId() : null, now);

        Doctor drNadia = createDoctor("nadia.hassan@medicare.local", encodedPassword, "Dr. Nadia Hassan",
                "+201011112202", "ar", dermatology, "EG-DERM-3192",
                "Board-certified dermatologist focused on eczema, acne therapy, and dermoscopy.",
                10, new BigDecimal("500.00"), "ClearSkin Medical Center", "18 El-Thawra St, Heliopolis, Cairo",
                ApprovalStatus.APPROVED, admin != null ? admin.getId() : null, now);

        Doctor drOmar = createDoctor("omar.tarek@medicare.local", encodedPassword, "Dr. Omar Tarek",
                "+201011112203", "en", pediatrics, "EG-PED-5820",
                "Pediatric specialist supporting childhood immunizations, respiratory health, and nutrition.",
                12, new BigDecimal("450.00"), "Maadi Kids Care", "9 Road 233, Degla, Maadi, Cairo",
                ApprovalStatus.APPROVED, admin != null ? admin.getId() : null, now);

        Doctor drSalma = createDoctor("salma.mansour@medicare.local", encodedPassword, "Dr. Salma Mansour",
                "+201011112204", "en", internalMed, "EG-INT-7731",
                "Internal medicine and endocrinology consultant managing diabetes, thyroid, and lipid disorders.",
                16, new BigDecimal("600.00"), "Zamalek Internal Care", "15 Brazil St, Zamalek, Cairo",
                ApprovalStatus.APPROVED, admin != null ? admin.getId() : null, now);

        Doctor drYoussef = createDoctor("youssef.adel@medicare.local", encodedPassword, "Dr. Youssef Adel",
                "+201011112205", "ar", orthopedics, "EG-ORTH-6204",
                "Orthopedic & sports injury surgeon specializing in knee and shoulder rehabilitation.",
                11, new BigDecimal("700.00"), "New Cairo Ortho Hub", "90th St Medical Park, New Cairo",
                ApprovalStatus.APPROVED, admin != null ? admin.getId() : null, now);

        Doctor drLaila = createDoctor("laila.nabil@medicare.local", encodedPassword, "Dr. Laila Nabil",
                "+201011112206", "ar", neurology, "EG-NEUR-2915",
                "Neurologist treating chronic headaches, neuropathies, and movement disorders.",
                9, new BigDecimal("750.00"), "Cairo Neuro Center", "71 Lebanon Sq, Mohandessin, Giza",
                ApprovalStatus.APPROVED, admin != null ? admin.getId() : null, now);

        createDoctor("pending.doctor@medicare.local", encodedPassword, "Dr. Hany Fouad",
                "+201011112207", "en", cardiology, "EG-CARD-9901",
                "Cardiology fellow awaiting credential verification.",
                5, new BigDecimal("400.00"), "Heliopolis Heart Care", "12 Merghany St, Cairo",
                ApprovalStatus.PENDING, null, now);

        // Weekly schedules (Sun-Thu 09:00-13:00 and 14:00-18:00 across all 7 days for easy demo slot visibility)
        for (Doctor d : List.of(drKarim, drNadia, drOmar, drSalma, drYoussef, drLaila)) {
            seedStandardSchedule(d.getUserId(), now);
        }

        // 4. Seed Patients + Health Profiles
        Patient pAhmed = createPatient("patient@medicare.local", encodedPassword, "Ahmed Samir",
                "+201200001001", "ar", LocalDate.of(1990, 4, 15), Gender.MALE, BloodType.A_POS,
                new BigDecimal("176.50"), new BigDecimal("81.00"), "14 El-Nasr St, Nasr City, Cairo",
                "Mona Samir", "+201200001002", now);

        Patient pMariam = createPatient("mariam.ali@medicare.local", encodedPassword, "Mariam Ali",
                "+201200001003", "ar", LocalDate.of(1995, 11, 22), Gender.FEMALE, BloodType.O_POS,
                new BigDecimal("164.00"), new BigDecimal("62.50"), "88 El-Horreya Rd, Alexandria",
                "Ali Mahmoud", "+201200001004", now);

        Patient pKhaled = createPatient("khaled.mostafa@medicare.local", encodedPassword, "Khaled Mostafa",
                "+201200001005", "en", LocalDate.of(1983, 7, 9), Gender.MALE, BloodType.B_POS,
                new BigDecimal("180.00"), new BigDecimal("88.00"), "31 Shooting Club St, Dokki, Giza",
                "Heba Mostafa", "+201200001006", now);

        // Patient medical records
        conditionRepository.save(new MedicalCondition(
                pAhmed.getUserId(), "Essential Hypertension",
                "Stage 1 primary hypertension monitored at home twice daily.",
                LocalDate.of(2023, 3, 10), ConditionStatus.MANAGED,
                "Low-sodium diet and regular cardio exercise.", now));
        conditionRepository.save(new MedicalCondition(
                pAhmed.getUserId(), "Mild Seasonal Asthma",
                "Triggered during spring dust storms.",
                LocalDate.of(2019, 4, 1), ConditionStatus.CHRONIC,
                "Carry rescue inhaler when traveling.", now));

        allergyRepository.save(new PatientAllergy(
                pAhmed.getUserId(), "Penicillin", "Generalized skin rash and urticaria",
                AllergySeverity.SEVERE, "Avoid all beta-lactam antibiotics unless cleared.", now));
        allergyRepository.save(new PatientAllergy(
                pMariam.getUserId(), "Ibuprofen", "Mild gastric discomfort",
                AllergySeverity.MILD, "Prefer acetaminophen.", now));

        medicationRepository.save(new PatientMedication(
                pAhmed.getUserId(), "Amlodipine", "5 mg", "Once daily (morning)",
                MedicationRoute.ORAL, LocalDate.of(2024, 1, 15), null,
                "Take with water at breakfast.", true, now));
        medicationRepository.save(new PatientMedication(
                pAhmed.getUserId(), "Salbutamol Inhaler", "100 mcg (2 puffs)", "As needed for wheezing",
                MedicationRoute.INHALED, LocalDate.of(2024, 3, 1), null,
                "PRN rescue inhaler.", true, now));

        // 5. Completed Past Appointments with Clinical Records & Reviews
        Instant past1Start = now.minus(Duration.ofDays(12));
        Instant past1End = past1Start.plus(Duration.ofMinutes(30));
        Appointment completed1 = createAppointmentWithStatus(
                pAhmed.getUserId(), drKarim.getUserId(), past1Start, past1End,
                AppointmentStatus.COMPLETED, "Routine Blood Pressure Follow-up",
                "Occasional morning mild headache over 5 days", LocalDate.of(2026, 11, 20),
                "Home BP averaging 134/86 mmHg", past1Start.minus(Duration.ofDays(2)));

        VisitNote note1 = new VisitNote(
                completed1.getId(), drKarim.getUserId(), pAhmed.getUserId(),
                "Routine hypertension check with mild morning headache",
                "Heart sounds S1/S2 normal, no murmurs, lungs clear bilaterally, no peripheral edema.",
                "Well-tolerated Stage 1 hypertension, borderline elevated morning readings.",
                "Continue Amlodipine 5mg daily, reduce dietary sodium below 2g/day, repeat lipid panel before next visit.",
                past1End
        );
        note1.setDiagnosis("Essential (primary) hypertension - I10");
        note1.setVitalsBp("132/84");
        note1.setVitalsHeartRate(74);
        note1.setVitalsTemperatureC(new BigDecimal("36.7"));
        note1.setFollowUpDate(LocalDate.now(clock.withZone(ZoneId.of("Africa/Cairo"))).plusDays(30));
        visitNoteRepository.save(note1);

        Prescription rx1 = new Prescription(completed1.getId(), drKarim.getUserId(), pAhmed.getUserId(),
                "Take morning dose consistently; track BP log for 4 weeks.", past1End);
        rx1.getItems().add(new PrescriptionItem(rx1, "Amlodipine", "5 mg", "Once daily",
                MedicationRoute.ORAL, 30, "Take after breakfast", 0));
        rx1.getItems().add(new PrescriptionItem(rx1, "Atorvastatin", "10 mg", "Once nightly",
                MedicationRoute.ORAL, 30, "Take before sleep", 1));
        prescriptionRepository.save(rx1);

        reviewRepository.save(new Review(completed1.getId(), drKarim.getUserId(), pAhmed.getUserId(),
                5, "Very attentive consultation. Explained my blood pressure log clearly and answered all questions.", past1End.plus(Duration.ofHours(3))));

        Instant past2Start = now.minus(Duration.ofDays(6));
        Instant past2End = past2Start.plus(Duration.ofMinutes(30));
        Appointment completed2 = createAppointmentWithStatus(
                pMariam.getUserId(), drNadia.getUserId(), past2Start, past2End,
                AppointmentStatus.COMPLETED, "Dry Skin & Eczema Flare",
                "Itchy dry patches on forearms", null, null, past2Start.minus(Duration.ofDays(1)));
        VisitNote note2 = new VisitNote(
                completed2.getId(), drNadia.getUserId(), pMariam.getUserId(),
                "Pruritic erythematous plaques on extensor forearms",
                "Mild xerosis and eczematous plaques without secondary infection.",
                "Mild atopic dermatitis flare",
                "Apply prescribed emollient twice daily and short-course topical hydrocortisone for 7 days.",
                past2End
        );
        note2.setDiagnosis("Atopic dermatitis flare - L20.9");
        visitNoteRepository.save(note2);
        reviewRepository.save(new Review(completed2.getId(), drNadia.getUserId(), pMariam.getUserId(),
                5, "Gentle and clear treatment plan. Skin improved within days.", past2End.plus(Duration.ofHours(2))));

        Instant past3Start = now.minus(Duration.ofDays(4));
        Instant past3End = past3Start.plus(Duration.ofMinutes(30));
        Appointment completed3 = createAppointmentWithStatus(
                pKhaled.getUserId(), drSalma.getUserId(), past3Start, past3End,
                AppointmentStatus.COMPLETED, "Annual Metabolic Screening",
                "Fatigue and routine checkup", null, null, past3Start.minus(Duration.ofDays(2)));
        reviewRepository.save(new Review(completed3.getId(), drSalma.getUserId(), pKhaled.getUserId(),
                4, "Thorough lab review and practical nutrition recommendations.", past3End.plus(Duration.ofHours(5))));

        // 6. Upcoming Confirmed & Pending Appointments aligned to schedule grid
        ZoneId cairo = ZoneId.of("Africa/Cairo");
        LocalDate futureDay1 = LocalDate.now(clock.withZone(cairo)).plusDays(2);
        Instant up1Start = ZonedDateTime.of(futureDay1, LocalTime.of(10, 0), cairo).toInstant();
        Appointment confirmedFuture = createAppointmentWithStatus(
                pAhmed.getUserId(), drSalma.getUserId(), up1Start, up1Start.plus(Duration.ofMinutes(30)),
                AppointmentStatus.CONFIRMED, "Lipid & Metabolic Checkup",
                "Annual blood work review", null, "Fasting lab results ready", now);

        LocalDate futureDay2 = LocalDate.now(clock.withZone(cairo)).plusDays(3);
        Instant up2Start = ZonedDateTime.of(futureDay2, LocalTime.of(11, 0), cairo).toInstant();
        Appointment pendingFuture = createAppointmentWithStatus(
                pMariam.getUserId(), drKarim.getUserId(), up2Start, up2Start.plus(Duration.ofMinutes(30)),
                AppointmentStatus.PENDING, "Palpitations Consultation",
                "Occasional rapid heartbeat after caffeine", null, null, now);

        notificationService.notifyUser(pAhmed.getUserId(), NotificationType.APPOINTMENT_CONFIRMED,
                confirmedFuture.getId(),
                Map.of("doctorName", drSalma.getUser().getFullName(), "startAt", up1Start.toString(), "timeZone", "Africa/Cairo"));
        notificationService.notifyUser(drKarim.getUserId(), NotificationType.APPOINTMENT_REQUESTED,
                pendingFuture.getId(),
                Map.of("patientName", "Mariam Ali", "startAt", up2Start.toString(), "timeZone", "Africa/Cairo"));

        log.info("Seeded MediCare dev dataset: 8 specialties, 7 doctors, 3 patients, clinical records, and appointments");
    }

    private Specialty saveSpecialty(String nameEn, String nameAr, String descEn, String descAr, Instant now) {
        return specialtyRepository.save(new Specialty(nameEn, nameAr, descEn, descAr, true, now));
    }

    private Doctor createDoctor(String email, String encodedPassword, String fullName, String phone, String lang,
                                Specialty specialty, String license, String bio, int exp, BigDecimal fee,
                                String clinicName, String clinicAddress, ApprovalStatus status, UUID approvedBy, Instant now) {
        User u = userRepository.save(new User(email, encodedPassword, Role.DOCTOR, fullName, phone, lang, now));
        Doctor doc = Doctor.createForUser(u, specialty, license, bio, exp, fee, clinicName, clinicAddress, "Africa/Cairo", now);
        doc.setApprovalStatus(status);
        if (status == ApprovalStatus.APPROVED) {
            doc.setApprovedAt(now);
            doc.setApprovedBy(approvedBy);
        }
        return doctorRepository.save(doc);
    }

    private void seedStandardSchedule(UUID doctorId, Instant now) {
        List<DoctorSchedule> blocks = new java.util.ArrayList<>();
        for (DayOfWeek day : DayOfWeek.values()) {
            blocks.add(new DoctorSchedule(doctorId, day.getValue(), LocalTime.of(9, 0), LocalTime.of(13, 0), now));
            blocks.add(new DoctorSchedule(doctorId, day.getValue(), LocalTime.of(14, 0), LocalTime.of(18, 0), now));
        }
        scheduleRepository.saveAll(blocks);
    }

    private Patient createPatient(String email, String encodedPassword, String fullName, String phone, String lang,
                                  LocalDate dob, Gender gender, BloodType bloodType, BigDecimal heightCm, BigDecimal weightKg,
                                  String address, String emergencyName, String emergencyPhone, Instant now) {
        User u = userRepository.save(new User(email, encodedPassword, Role.PATIENT, fullName, phone, lang, now));
        Patient p = Patient.createForUser(u, now);
        p.setDateOfBirth(dob);
        p.setGender(gender);
        p.setBloodType(bloodType);
        p.setHeightCm(heightCm);
        p.setWeightKg(weightKg);
        p.setAddress(address);
        p.setEmergencyContactName(emergencyName);
        p.setEmergencyContactPhone(emergencyPhone);
        return patientRepository.save(p);
    }

    private Appointment createAppointmentWithStatus(UUID patientId, UUID doctorId, Instant startAt, Instant endAt,
                                                    AppointmentStatus status, String reason, String symptoms,
                                                    LocalDate symptomsStartedOn, String notes, Instant createdAt) {
        Appointment appt = new Appointment(patientId, doctorId, startAt, endAt, reason, symptoms, symptomsStartedOn, notes, createdAt);
        appt.setStatus(status);
        appt = appointmentRepository.save(appt);
        historyRepository.save(new AppointmentStatusHistory(
                appt.getId(), null, status.name(), patientId, reason, null, startAt, createdAt));
        return appt;
    }
}
