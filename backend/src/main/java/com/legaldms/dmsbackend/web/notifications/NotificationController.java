package com.legaldms.dmsbackend.web.notifications;

import com.legaldms.dmsbackend.service.NotificationService;
import com.legaldms.dmsbackend.web.CurrentUser;
import com.legaldms.dmsbackend.web.dto.NotificationResponse;
import com.legaldms.dmsbackend.web.dto.PageResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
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
    public PageResponse<NotificationResponse> list(@RequestParam(required = false) Boolean unread,
                                                   Pageable pageable,
                                                   Authentication authentication) {
        return notificationService.list(CurrentUser.require(authentication).getId(),
                Boolean.TRUE.equals(unread), pageable);
    }

    @PostMapping("/{id}/read")
    public ResponseEntity<Void> markRead(@PathVariable UUID id, Authentication authentication) {
        notificationService.markRead(id, CurrentUser.require(authentication).getId());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/read-all")
    public ResponseEntity<Void> markAllRead(Authentication authentication) {
        notificationService.markAllRead(CurrentUser.require(authentication).getId());
        return ResponseEntity.noContent().build();
    }
}
