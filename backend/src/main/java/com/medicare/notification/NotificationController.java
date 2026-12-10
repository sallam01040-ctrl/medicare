package com.medicare.notification;

import com.medicare.common.web.PageResponse;
import com.medicare.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
@Tag(name = "Notifications", description = "Localized user notifications and read status management")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    @Operation(summary = "List current user notifications (paginated)")
    public PageResponse<NotificationDtos.NotificationDto> list(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return notificationService.listForUser(user.getUserId(), page, size);
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Count unread notifications for current user")
    public NotificationDtos.UnreadCountResponse unreadCount(@AuthenticationPrincipal AuthenticatedUser user) {
        return notificationService.unreadCount(user.getUserId());
    }

    @PostMapping("/{id}/read")
    @Operation(summary = "Mark a notification as read")
    public NotificationDtos.NotificationDto markRead(@AuthenticationPrincipal AuthenticatedUser user,
                                                     @PathVariable UUID id) {
        return notificationService.markRead(user.getUserId(), id);
    }

    @PostMapping("/read-all")
    @Operation(summary = "Mark all notifications as read for current user")
    public NotificationDtos.MarkAllReadResponse markAllRead(@AuthenticationPrincipal AuthenticatedUser user) {
        return notificationService.markAllRead(user.getUserId());
    }
}
