package com.legaldms.dmsbackend.web.dto;

import com.legaldms.dmsbackend.domain.Notification;

import java.time.OffsetDateTime;
import java.util.UUID;

public record NotificationResponse(
        UUID id,
        String type,
        String message,
        UUID documentId,
        String documentTitle,
        boolean read,
        OffsetDateTime readAt,
        OffsetDateTime createdAt
) {
    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getType(),
                notification.getMessage(),
                notification.getDocument() != null ? notification.getDocument().getId() : null,
                notification.getDocument() != null ? notification.getDocument().getTitle() : null,
                notification.getReadAt() != null,
                notification.getReadAt(),
                notification.getCreatedAt()
        );
    }
}
