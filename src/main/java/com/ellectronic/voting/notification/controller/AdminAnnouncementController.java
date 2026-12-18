package com.ellectronic.voting.notification.controller;

import com.ellectronic.voting.common.dto.PageResponse;
import com.ellectronic.voting.common.response.ApiResponse;
import com.ellectronic.voting.notification.dto.AnnouncementResponse;
import com.ellectronic.voting.notification.dto.CreateAnnouncementRequest;
import com.ellectronic.voting.notification.enums.AnnouncementRecipientType;
import com.ellectronic.voting.notification.service.NotificationService;
import com.ellectronic.voting.security.support.AdminAuthorizations;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/admin/announcements")
public class AdminAnnouncementController {

  private final NotificationService notificationService;

  public AdminAnnouncementController(NotificationService notificationService) {
    this.notificationService = notificationService;
  }

  @PostMapping
  @PreAuthorize(AdminAuthorizations.ANNOUNCEMENT_CREATE)
  public ResponseEntity<ApiResponse<AnnouncementResponse>> create(
    @Valid @RequestBody CreateAnnouncementRequest request
  ) {
    return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(
      "Announcement created successfully",
      notificationService.createAnnouncement(request)
    ));
  }

  @GetMapping
  @PreAuthorize(AdminAuthorizations.ANNOUNCEMENT_VIEW)
  public ResponseEntity<ApiResponse<PageResponse<AnnouncementResponse>>> history(
    @RequestParam(required = false) Integer page,
    @RequestParam(required = false) Integer size,
    @RequestParam(required = false) AnnouncementRecipientType recipientType,
    @RequestParam(required = false) UUID electionId
  ) {
    return ResponseEntity.ok(ApiResponse.success(
      "Announcements retrieved successfully",
      notificationService.announcementHistory(page, size, recipientType, electionId)
    ));
  }
}
