package com.ellectronic.voting.notification.controller;

import com.ellectronic.voting.common.dto.PageResponse;
import com.ellectronic.voting.common.response.ApiResponse;
import com.ellectronic.voting.notification.dto.NotificationResponse;
import com.ellectronic.voting.notification.dto.UnreadNotificationCountResponse;
import com.ellectronic.voting.notification.service.NotificationService;
import com.ellectronic.voting.security.support.AdminAuthorizations;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

  private final NotificationService notificationService;

  public NotificationController(NotificationService notificationService) {
    this.notificationService = notificationService;
  }

  @GetMapping
  @PreAuthorize(AdminAuthorizations.NOTIFICATION_VIEW)
  public ResponseEntity<ApiResponse<PageResponse<NotificationResponse>>> list(
    @RequestParam(required = false) Integer page,
    @RequestParam(required = false) Integer size,
    @RequestParam(required = false) Boolean read
  ) {
    return ResponseEntity.ok(ApiResponse.success(
      "Notifications retrieved successfully",
      notificationService.list(page, size, read)
    ));
  }

  @PatchMapping("/{notificationId}/read")
  @PreAuthorize(AdminAuthorizations.NOTIFICATION_VIEW)
  public ResponseEntity<ApiResponse<NotificationResponse>> markRead(
    @PathVariable UUID notificationId
  ) {
    return ResponseEntity.ok(ApiResponse.success(
      "Notification marked as read",
      notificationService.markRead(notificationId)
    ));
  }

  @PatchMapping("/read-all")
  @PreAuthorize(AdminAuthorizations.NOTIFICATION_VIEW)
  public ResponseEntity<ApiResponse<Void>> markAllRead() {
    notificationService.markAllRead();
    return ResponseEntity.ok(ApiResponse.success("All notifications marked as read"));
  }

  @GetMapping("/unread-count")
  @PreAuthorize(AdminAuthorizations.NOTIFICATION_VIEW)
  public ResponseEntity<ApiResponse<UnreadNotificationCountResponse>> unreadCount() {
    return ResponseEntity.ok(ApiResponse.success(
      "Unread notification count retrieved successfully",
      notificationService.unreadCount()
    ));
  }
}
