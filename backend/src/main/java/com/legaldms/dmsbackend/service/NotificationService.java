package com.legaldms.dmsbackend.service;

import com.legaldms.dmsbackend.domain.Document;
import com.legaldms.dmsbackend.domain.Notification;
import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.repository.NotificationRepository;
import com.legaldms.dmsbackend.repository.UserRepository;
import com.legaldms.dmsbackend.web.dto.NotificationResponse;
import com.legaldms.dmsbackend.web.dto.PageResponse;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;

/**
 * Creates and manages in-app notifications. Notification creation joins the
 * caller's transaction so a business action and its notification are atomic.
 */
@Service
public class NotificationService {

    public static final String TYPE_DOCUMENT_SHARED = "DOCUMENT_SHARED";
    public static final String TYPE_SHARE_EXPIRING = "SHARE_EXPIRING";
    public static final String TYPE_APPROVAL_REQUESTED = "APPROVAL_REQUESTED";
    public static final String TYPE_APPROVAL_APPROVED = "APPROVAL_APPROVED";
    public static final String TYPE_APPROVAL_REJECTED = "APPROVAL_REJECTED";
    public static final String TYPE_PASSWORD_RESET_REQUESTED = "PASSWORD_RESET_REQUESTED";

    private static final Set<String> SORT_FIELDS = Set.of("createdAt", "readAt", "type");

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(NotificationRepository notificationRepository,
                               UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public Notification create(User recipient, String type, String message, Document document) {
        Notification notification = new Notification();
        notification.setUser(recipient);
        notification.setType(type);
        notification.setMessage(message);
        notification.setDocument(document);
        notification.setCreatedAt(OffsetDateTime.now(ZoneOffset.UTC));
        return notificationRepository.save(notification);
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> list(UUID userId, boolean unreadOnly, Pageable pageable) {
        User user = requireUser(userId);
        Pageable sanitized = PageableSupport.sanitize(
                pageable, SORT_FIELDS, Sort.by(Sort.Direction.DESC, "createdAt"));
        var page = unreadOnly
                ? notificationRepository.findByUserAndReadAtIsNull(user, sanitized)
                : notificationRepository.findByUser(user, sanitized);
        return PageResponse.from(page.map(NotificationResponse::from));
    }

    @Transactional
    public void markRead(UUID notificationId, UUID userId) {
        Notification notification = notificationRepository.findById(notificationId)
                .filter(n -> n.getUser() != null && userId.equals(n.getUser().getId()))
                .orElseThrow(() -> new EntityNotFoundException("Notification not found"));
        if (notification.getReadAt() == null) {
            notification.setReadAt(OffsetDateTime.now(ZoneOffset.UTC));
            notificationRepository.save(notification);
        }
    }

    @Transactional
    public void markAllRead(UUID userId) {
        User user = requireUser(userId);
        notificationRepository.markAllReadForUser(user, OffsetDateTime.now(ZoneOffset.UTC));
    }

    private User requireUser(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new InsufficientAuthenticationException("Not authenticated"));
    }
}
