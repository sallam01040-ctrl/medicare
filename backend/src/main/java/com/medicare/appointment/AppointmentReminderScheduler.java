package com.medicare.appointment;

import com.medicare.doctor.Doctor;
import com.medicare.doctor.DoctorRepository;
import com.medicare.notification.NotificationService;
import com.medicare.notification.NotificationType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@Component
@ConditionalOnProperty(name = "medicare.reminders.enabled", havingValue = "true", matchIfMissing = true)
public class AppointmentReminderScheduler {

    private static final Logger log = LoggerFactory.getLogger(AppointmentReminderScheduler.class);

    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final NotificationService notificationService;
    private final Clock clock;

    public AppointmentReminderScheduler(AppointmentRepository appointmentRepository,
                                        DoctorRepository doctorRepository,
                                        NotificationService notificationService,
                                        Clock clock) {
        this.appointmentRepository = appointmentRepository;
        this.doctorRepository = doctorRepository;
        this.notificationService = notificationService;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "PT5M")
    @Transactional
    public void sendUpcomingReminders() {
        Instant now = clock.instant();
        Instant windowEnd = now.plus(Duration.ofHours(24));
        List<Appointment> due = appointmentRepository.findDueForReminder(now, windowEnd);
        for (Appointment appt : due) {
            Doctor doc = doctorRepository.findWithUserAndSpecialtyById(appt.getDoctorId()).orElse(null);
            if (doc == null) {
                continue;
            }
            notificationService.notifyUser(
                    appt.getPatientId(),
                    NotificationType.APPOINTMENT_REMINDER,
                    appt.getId(),
                    Map.of(
                            "doctorName", doc.getUser().getFullName(),
                            "startAt", appt.getStartAt().toString(),
                            "timeZone", doc.getTimeZone()
                    )
            );
            appt.setReminderSentAt(now);
            appointmentRepository.save(appt);
        }
        if (!due.isEmpty()) {
            log.info("Dispatched {} appointment reminder notifications", due.size());
        }
    }
}
