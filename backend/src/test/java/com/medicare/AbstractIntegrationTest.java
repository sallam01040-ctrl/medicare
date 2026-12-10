package com.medicare;

import com.medicare.appointment.AppointmentRepository;
import com.medicare.auth.AuthDtos;
import com.medicare.auth.RefreshTokenRepository;
import com.medicare.common.audit.AuditLogRepository;
import com.medicare.doctor.ApprovalStatus;
import com.medicare.doctor.Doctor;
import com.medicare.doctor.DoctorRepository;
import com.medicare.doctor.DoctorSchedule;
import com.medicare.doctor.DoctorScheduleRepository;
import com.medicare.notification.NotificationRepository;
import com.medicare.patient.BloodType;
import com.medicare.patient.Gender;
import com.medicare.patient.PatientRepository;
import com.medicare.specialty.Specialty;
import com.medicare.specialty.SpecialtyRepository;
import com.medicare.user.Role;
import com.medicare.user.User;
import com.medicare.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, TestMailOutboxConfiguration.class})
public abstract class AbstractIntegrationTest {

    @LocalServerPort
    protected int port;

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected PatientRepository patientRepository;

    @Autowired
    protected DoctorRepository doctorRepository;

    @Autowired
    protected DoctorScheduleRepository doctorScheduleRepository;

    @Autowired
    protected SpecialtyRepository specialtyRepository;

    @Autowired
    protected AppointmentRepository appointmentRepository;

    @Autowired
    protected AuditLogRepository auditLogRepository;

    @Autowired
    protected NotificationRepository notificationRepository;

    @Autowired
    protected RefreshTokenRepository refreshTokenRepository;

    @Autowired
    protected PasswordEncoder passwordEncoder;

    @Autowired
    protected TestMailOutboxConfiguration.CapturingPasswordResetMailDispatcher mailOutbox;

    @BeforeEach
    void cleanDatabase() {
        jdbcTemplate.execute("""
                TRUNCATE TABLE
                    audit_logs,
                    notifications,
                    reviews,
                    prescription_items,
                    prescriptions,
                    visit_notes,
                    appointment_status_history,
                    appointments,
                    doctor_time_off,
                    doctor_schedules,
                    patient_medications,
                    patient_allergies,
                    medical_conditions,
                    doctors,
                    patients,
                    specialties,
                    password_reset_tokens,
                    refresh_tokens,
                    users
                CASCADE
                """);
        mailOutbox.clear();
    }

    protected User seedAdmin(String email, String rawPassword, String fullName) {
        User admin = new User(
                email,
                passwordEncoder.encode(rawPassword),
                Role.ADMIN,
                fullName,
                "+201000000001",
                "en",
                Instant.now()
        );
        return userRepository.save(admin);
    }

    protected Specialty seedSpecialty(String nameEn, String nameAr) {
        return specialtyRepository.save(new Specialty(nameEn, nameAr, "Description EN", "وصف عربي", true, Instant.now()));
    }

    protected AuthDtos.AuthResponse registerPatient(String email, String password, String fullName) throws Exception {
        AuthDtos.RegisterPatientRequest req = new AuthDtos.RegisterPatientRequest(
                email, password, fullName, "+201234567890", "en",
                LocalDate.of(1992, 5, 10), Gender.MALE, BloodType.O_POS
        );
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register/patient")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readValue(result.getResponse().getContentAsString(), AuthDtos.AuthResponse.class);
    }

    protected AuthDtos.AuthResponse registerDoctor(String email, String password, String fullName,
                                                   UUID specialtyId, String licenseNumber) throws Exception {
        AuthDtos.RegisterDoctorRequest req = new AuthDtos.RegisterDoctorRequest(
                email, password, fullName, "+201099887766", "en",
                specialtyId, licenseNumber, "Experienced specialist",
                8, new BigDecimal("500.00"), "Care Clinic", "10 Nile St, Cairo", "Africa/Cairo"
        );
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register/doctor")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readValue(result.getResponse().getContentAsString(), AuthDtos.AuthResponse.class);
    }

    protected AuthDtos.AuthResponse login(String email, String password) throws Exception {
        AuthDtos.LoginRequest req = new AuthDtos.LoginRequest(email, password);
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readValue(result.getResponse().getContentAsString(), AuthDtos.AuthResponse.class);
    }

    protected void approveDoctorDirect(UUID doctorId, UUID adminId) {
        Doctor doc = doctorRepository.findById(doctorId).orElseThrow();
        doc.setApprovalStatus(ApprovalStatus.APPROVED);
        doc.setApprovedAt(Instant.now());
        doc.setApprovedBy(adminId);
        doctorRepository.save(doc);
    }

    protected void seedAllDayDoctorSchedule(UUID doctorId) {
        Instant now = Instant.now();
        List<DoctorSchedule> blocks = new ArrayList<>();
        for (DayOfWeek day : DayOfWeek.values()) {
            blocks.add(new DoctorSchedule(doctorId, day.getValue(), LocalTime.of(9, 0), LocalTime.of(13, 0), now));
            blocks.add(new DoctorSchedule(doctorId, day.getValue(), LocalTime.of(14, 0), LocalTime.of(18, 0), now));
        }
        doctorScheduleRepository.saveAll(blocks);
    }

    protected JsonNode parseJson(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }
}
