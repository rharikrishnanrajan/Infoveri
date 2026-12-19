package com.legaldms.dmsbackend.service;

import com.legaldms.dmsbackend.domain.Document;
import com.legaldms.dmsbackend.domain.DocumentShare;
import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.repository.DocumentShareRepository;
import com.legaldms.dmsbackend.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ShareExpiryNotificationJobTest {

    private static final OffsetDateTime NOW = OffsetDateTime.parse("2026-01-10T12:00:00Z");

    private DocumentShareRepository shareRepository;
    private NotificationRepository notificationRepository;
    private NotificationService notificationService;
    private ShareExpiryNotificationJob job;

    @BeforeEach
    void setUp() {
        shareRepository = mock(DocumentShareRepository.class);
        notificationRepository = mock(NotificationRepository.class);
        notificationService = mock(NotificationService.class);
        job = new ShareExpiryNotificationJob(shareRepository, notificationRepository, notificationService);
    }

    @Test
    void createsNotificationForActiveShareExpiringWithin24Hours() {
        User recipient = user();
        Document document = document("Contract draft");
        DocumentShare share = share(recipient, document, NOW.minusDays(2));
        when(shareRepository.findByRevokedAtIsNullAndExpiresAtIsNotNullAndExpiresAtAfterAndExpiresAtBefore(
                NOW, NOW.plusHours(24))).thenReturn(List.of(share));
        when(notificationRepository.existsByUserAndTypeAndDocumentAndCreatedAtGreaterThanEqual(
                recipient, NotificationService.TYPE_SHARE_EXPIRING, document, share.getCreatedAt()))
                .thenReturn(false);

        int created = job.notifyExpiringShares(NOW);

        assertThat(created).isEqualTo(1);
        ArgumentCaptor<String> messageCaptor = ArgumentCaptor.forClass(String.class);
        verify(notificationService).create(eq(recipient),
                eq(NotificationService.TYPE_SHARE_EXPIRING),
                messageCaptor.capture(),
                eq(document));
        assertThat(messageCaptor.getValue()).contains("Contract draft").contains("24 hours");
    }

    @Test
    void skipsSharesAlreadyNotifiedInThisShareLifetime() {
        User recipient = user();
        Document document = document("Already notified");
        DocumentShare share = share(recipient, document, NOW.minusDays(2));
        when(shareRepository.findByRevokedAtIsNullAndExpiresAtIsNotNullAndExpiresAtAfterAndExpiresAtBefore(
                NOW, NOW.plusHours(24))).thenReturn(List.of(share));
        when(notificationRepository.existsByUserAndTypeAndDocumentAndCreatedAtGreaterThanEqual(
                recipient, NotificationService.TYPE_SHARE_EXPIRING, document, share.getCreatedAt()))
                .thenReturn(true);

        int created = job.notifyExpiringShares(NOW);

        assertThat(created).isZero();
        verify(notificationService, never()).create(any(), anyString(), anyString(), any());
    }

    @Test
    void skipsMalformedSharesWithoutRecipientOrDocument() {
        Document document = document("Orphan");
        DocumentShare withoutRecipient = share(null, document, NOW.minusDays(1));
        DocumentShare withoutDocument = share(user(), null, NOW.minusDays(1));
        when(shareRepository.findByRevokedAtIsNullAndExpiresAtIsNotNullAndExpiresAtAfterAndExpiresAtBefore(
                NOW, NOW.plusHours(24))).thenReturn(List.of(withoutRecipient, withoutDocument));

        int created = job.notifyExpiringShares(NOW);

        assertThat(created).isZero();
        verify(notificationService, never()).create(any(), anyString(), anyString(), any());
    }

    private static User user() {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("recipient@example.test");
        user.setFullName("Recipient");
        return user;
    }

    private static Document document(String title) {
        Document document = new Document();
        document.setId(UUID.randomUUID());
        document.setTitle(title);
        return document;
    }

    private static DocumentShare share(User recipient, Document document, OffsetDateTime createdAt) {
        DocumentShare share = new DocumentShare();
        share.setId(UUID.randomUUID());
        share.setSharedWith(recipient);
        share.setDocument(document);
        share.setCreatedAt(createdAt);
        share.setExpiresAt(NOW.plusHours(10));
        return share;
    }
}
