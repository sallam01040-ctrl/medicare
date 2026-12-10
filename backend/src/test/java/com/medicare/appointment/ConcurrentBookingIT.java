package com.medicare.appointment;

import com.medicare.AbstractIntegrationTest;
import com.medicare.auth.AuthDtos;
import com.medicare.specialty.Specialty;
import com.medicare.user.User;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ConcurrentBookingIT extends AbstractIntegrationTest {

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @Test
    void concurrentDoctorSlotBookingAllowsExactlyOneWinner() throws Exception {
        User admin = seedAdmin("admin@medicare.test", "AdminPass123", "Admin");
        Specialty spec = seedSpecialty("Cardiology", "القلب");
        AuthDtos.AuthResponse doc = registerDoctor("dr.busy@medicare.test", "Pass1234", "Dr. Busy",
                spec.getId(), "LIC-CONC-1");
        approveDoctorDirect(doc.user().id(), admin.getId());
        seedAllDayDoctorSchedule(doc.user().id());

        int threadCount = 10;
        List<String> patientTokens = new ArrayList<>();
        for (int i = 0; i < threadCount; i++) {
            patientTokens.add(registerPatient("conc.pat" + i + "@medicare.test", "Pass1234", "Patient " + i).accessToken());
        }

        ZoneId cairo = ZoneId.of("Africa/Cairo");
        Instant targetSlot = ZonedDateTime.of(LocalDate.now(cairo).plusDays(4), LocalTime.of(10, 0), cairo).toInstant();
        String body = objectMapper.writeValueAsString(new AppointmentDtos.BookAppointmentRequest(
                doc.user().id(), targetSlot, "Concurrent booking test", null, null, null));

        CyclicBarrier barrier = new CyclicBarrier(threadCount);
        ExecutorService pool = Executors.newFixedThreadPool(threadCount);
        List<Future<HttpResponse<String>>> futures = new ArrayList<>();

        for (int i = 0; i < threadCount; i++) {
            final String token = patientTokens.get(i);
            Callable<HttpResponse<String>> task = () -> {
                barrier.await();
                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create("http://localhost:" + port + "/api/v1/appointments"))
                        .header("Authorization", "Bearer " + token)
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(body))
                        .build();
                return httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            };
            futures.add(pool.submit(task));
        }

        int created = 0;
        int conflicts = 0;
        for (Future<HttpResponse<String>> f : futures) {
            HttpResponse<String> resp = f.get();
            if (resp.statusCode() == 201) {
                created++;
            } else if (resp.statusCode() == 409) {
                JsonNode err = objectMapper.readTree(resp.body());
                assertEquals("SLOT_UNAVAILABLE", err.get("code").asString());
                conflicts++;
            } else {
                throw new AssertionError("Unexpected status " + resp.statusCode() + ": " + resp.body());
            }
        }
        pool.shutdown();

        assertEquals(1, created);
        assertEquals(threadCount - 1, conflicts);
        assertEquals(1, appointmentRepository.countByDoctorIdAndStatus(doc.user().id(), AppointmentStatus.PENDING));
    }

    @Test
    void concurrentSamePatientDifferentDoctorsPreventsOverlap() throws Exception {
        User admin = seedAdmin("admin@medicare.test", "AdminPass123", "Admin");
        Specialty spec = seedSpecialty("Neurology", "الأعصاب");

        AuthDtos.AuthResponse doc1 = registerDoctor("dr.a@medicare.test", "Pass1234", "Dr. Alpha",
                spec.getId(), "LIC-PAT-1");
        AuthDtos.AuthResponse doc2 = registerDoctor("dr.b@medicare.test", "Pass1234", "Dr. Beta",
                spec.getId(), "LIC-PAT-2");
        approveDoctorDirect(doc1.user().id(), admin.getId());
        approveDoctorDirect(doc2.user().id(), admin.getId());
        seedAllDayDoctorSchedule(doc1.user().id());
        seedAllDayDoctorSchedule(doc2.user().id());

        AuthDtos.AuthResponse patient = registerPatient("overlap.pat@medicare.test", "Pass1234", "Same Patient");

        ZoneId cairo = ZoneId.of("Africa/Cairo");
        Instant targetSlot = ZonedDateTime.of(LocalDate.now(cairo).plusDays(5), LocalTime.of(15, 0), cairo).toInstant();

        String body1 = objectMapper.writeValueAsString(new AppointmentDtos.BookAppointmentRequest(
                doc1.user().id(), targetSlot, "Consult Alpha", null, null, null));
        String body2 = objectMapper.writeValueAsString(new AppointmentDtos.BookAppointmentRequest(
                doc2.user().id(), targetSlot, "Consult Beta", null, null, null));

        CyclicBarrier barrier = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);

        Future<HttpResponse<String>> f1 = pool.submit(() -> {
            barrier.await();
            return sendBookRequest(patient.accessToken(), body1);
        });
        Future<HttpResponse<String>> f2 = pool.submit(() -> {
            barrier.await();
            return sendBookRequest(patient.accessToken(), body2);
        });

        HttpResponse<String> r1 = f1.get();
        HttpResponse<String> r2 = f2.get();
        pool.shutdown();

        List<HttpResponse<String>> responses = List.of(r1, r2);
        long createdCount = responses.stream().filter(r -> r.statusCode() == 201).count();
        long conflictCount = responses.stream().filter(r -> r.statusCode() == 409).count();

        assertEquals(1, createdCount);
        assertEquals(1, conflictCount);

        HttpResponse<String> conflictResp = responses.stream().filter(r -> r.statusCode() == 409).findFirst().orElseThrow();
        JsonNode err = objectMapper.readTree(conflictResp.body());
        assertEquals("PATIENT_TIME_CONFLICT", err.get("code").asString());
        assertEquals(1, appointmentRepository.findAllByPatientIdOrderByStartAtDesc(patient.user().id()).size());
    }

    private HttpResponse<String> sendBookRequest(String token, String jsonBody) throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/api/v1/appointments"))
                .header("Authorization", "Bearer " + token)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();
        return httpClient.send(req, HttpResponse.BodyHandlers.ofString());
    }
}
