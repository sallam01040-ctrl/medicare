package com.medicare.notification;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public final class NotificationDtos {

    private NotificationDtos() {}

    public record NotificationDto(
            UUID id,
            NotificationType type,
            UUID appointmentId,
            Map<String, Object> params,
            String title,
            String body,
            boolean read,
            Instant readAt,
            Instant createdAt
    ) {}

    public record UnreadCountResponse(long count) {}

    public record MarkAllReadResponse(int updated) {}
}
