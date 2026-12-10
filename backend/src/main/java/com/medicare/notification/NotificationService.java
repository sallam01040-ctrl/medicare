package com.medicare.notification;

import com.medicare.common.exception.ApiException;
import com.medicare.common.exception.ErrorCode;
import com.medicare.common.web.PageResponse;
import com.medicare.config.MedicareProperties;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class NotificationService {

    private static final DateTimeFormatter DISPLAY_DT_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final NotificationRepository notificationRepository;
    private final ObjectMapper objectMapper;
    private final MessageSource messageSource;
    private final MedicareProperties properties;
    private final Clock clock;

    public NotificationService(NotificationRepository notificationRepository,
                               ObjectMapper objectMapper,
                               MessageSource messageSource,
                               MedicareProperties properties,
                               Clock clock) {
        this.notificationRepository = notificationRepository;
        this.objectMapper = objectMapper;
        this.messageSource = messageSource;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional
    public void notifyUser(UUID userId, NotificationType type, UUID appointmentId, Map<String, ?> params) {
        String serialized = "{}";
        if (params != null && !params.isEmpty()) {
            try {
                serialized = objectMapper.writeValueAsString(params);
            } catch (Exception ignored) {
                serialized = "{}";
            }
        }
        Notification notification = new Notification(userId, type, appointmentId, serialized, clock.instant());
        notificationRepository.save(notification);
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationDtos.NotificationDto> listForUser(UUID userId, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Locale locale = LocaleContextHolder.getLocale();
        Page<NotificationDtos.NotificationDto> result = notificationRepository
                .findAllByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(safePage, safeSize))
                .map(n -> toDto(n, locale));
        return PageResponse.from(result);
    }

    @Transactional(readOnly = true)
    public NotificationDtos.UnreadCountResponse unreadCount(UUID userId) {
        return new NotificationDtos.UnreadCountResponse(notificationRepository.countByUserIdAndReadAtIsNull(userId));
    }

    @Transactional
    public NotificationDtos.NotificationDto markRead(UUID userId, UUID notificationId) {
        Notification notification = notificationRepository.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        if (notification.getReadAt() == null) {
            notification.setReadAt(clock.instant());
            notification = notificationRepository.save(notification);
        }
        return toDto(notification, LocaleContextHolder.getLocale());
    }

    @Transactional
    public NotificationDtos.MarkAllReadResponse markAllRead(UUID userId) {
        int updated = notificationRepository.markAllRead(userId, clock.instant());
        return new NotificationDtos.MarkAllReadResponse(updated);
    }

    private NotificationDtos.NotificationDto toDto(Notification n, Locale locale) {
        Map<String, Object> parsedParams = parseParams(n.getParams());
        Object[] args = resolveArgs(n.getType(), parsedParams);
        String title = messageSource.getMessage(
                "notification." + n.getType().name() + ".title",
                args,
                n.getType().name(),
                locale
        );
        String body = messageSource.getMessage(
                "notification." + n.getType().name() + ".body",
                args,
                "",
                locale
        );
        return new NotificationDtos.NotificationDto(
                n.getId(),
                n.getType(),
                n.getAppointmentId(),
                parsedParams,
                title,
                body,
                n.getReadAt() != null,
                n.getReadAt(),
                n.getCreatedAt()
        );
    }

    private Map<String, Object> parseParams(String raw) {
        if (raw == null || raw.isBlank()) {
            return Collections.emptyMap();
        }
        try {
            return objectMapper.readValue(raw, new TypeReference<>() {});
        } catch (Exception ex) {
            return Collections.emptyMap();
        }
    }

    private Object[] resolveArgs(NotificationType type, Map<String, Object> params) {
        return switch (type) {
            case APPOINTMENT_REQUESTED, APPOINTMENT_RESCHEDULED -> new Object[]{
                    str(params, "patientName", ""),
                    formatStartAt(params)
            };
            case APPOINTMENT_CONFIRMED, APPOINTMENT_REMINDER -> new Object[]{
                    str(params, "doctorName", ""),
                    formatStartAt(params)
            };
            case APPOINTMENT_REJECTED -> new Object[]{
                    str(params, "doctorName", ""),
                    str(params, "reason", "")
            };
            case APPOINTMENT_CANCELLED -> new Object[]{
                    str(params, "actorName", ""),
                    formatStartAt(params),
                    str(params, "reason", "")
            };
            case PRESCRIPTION_ISSUED -> new Object[]{
                    str(params, "doctorName", "")
            };
            case DOCTOR_APPROVED -> new Object[]{};
            case DOCTOR_REJECTED -> new Object[]{
                    str(params, "reason", "")
            };
        };
    }

    private String str(Map<String, Object> map, String key, String fallback) {
        Object val = map.get(key);
        return val != null ? val.toString() : fallback;
    }

    private String formatStartAt(Map<String, Object> params) {
        Object raw = params.get("startAt");
        if (raw == null) {
            return "";
        }
        try {
            Instant instant = Instant.parse(raw.toString());
            ZoneId zone = ZoneId.of(str(params, "timeZone",
                    properties.clinic() != null && properties.clinic().defaultZone() != null
                            ? properties.clinic().defaultZone()
                            : "Africa/Cairo"));
            return DISPLAY_DT_FORMAT.format(instant.atZone(zone));
        } catch (Exception ex) {
            return raw.toString();
        }
    }
}
