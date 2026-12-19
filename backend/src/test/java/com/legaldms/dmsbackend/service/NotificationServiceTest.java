package com.legaldms.dmsbackend.service;

import com.legaldms.dmsbackend.domain.Document;
import com.legaldms.dmsbackend.domain.Notification;
import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.domain.enums.UserRole;
import com.legaldms.dmsbackend.domain.enums.UserStatus;
import com.legaldms.dmsbackend.repository.NotificationRepository;
import com.legaldms.dmsbackend.repository.UserRepository;
import com.legaldms.dmsbackend.web.dto.NotificationResponse;
import com.legaldms.dmsbackend.web.dto.PageResponse;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificationServiceTest {

    private NotificationRepository notificationRepository;
    private UserRepository userRepository;
    private NotificationService service;

    @BeforeEach
    void setUp() {
        notificationRepository = mock(NotificationRepository.class);
        userRepository = mock(UserRepository.class);
        service = new NotificationService(notificationRepository, userRepository);
    }

    @Test
    void createStoresNotificationForRecipientAndDocument() {
        User recipient = user();
        Document document = document();
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> {
            Notification notification = inv.getArgument(0);
            notification.setId(UUID.randomUUID());
            return notification;
        });

        Notification created = service.create(recipient, NotificationService.TYPE_DOCUMENT_SHARED,
                "Shared with you", document);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        Notification saved = captor.getValue();
        assertThat(saved.getUser()).isSameAs(recipient);
        assertThat(saved.getType()).isEqualTo(NotificationService.TYPE_DOCUMENT_SHARED);
        assertThat(saved.getMessage()).isEqualTo("Shared with you");
        assertThat(saved.getDocument()).isSameAs(document);
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(created.getId()).isNotNull();
    }

    @Test
    void listMapsPageAndFiltersUnread() {
        User recipient = user();
        Notification notification = notification(recipient, document());
        when(userRepository.findById(recipient.getId())).thenReturn(Optional.of(recipient));
        when(notificationRepository.findByUserAndReadAtIsNull(eq(recipient), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(notification), PageRequest.of(0, 20), 1));

        PageResponse<NotificationResponse> page = service.list(
                recipient.getId(), true, PageRequest.of(0, 20));

        assertThat(page.totalElements()).isEqualTo(1);
        assertThat(page.page()).isZero();
        assertThat(page.size()).isEqualTo(20);
        NotificationResponse item = page.content().get(0);
        assertThat(item.id()).isEqualTo(notification.getId());
        assertThat(item.type()).isEqualTo("DOCUMENT_SHARED");
        assertThat(item.documentId()).isEqualTo(notification.getDocument().getId());
        assertThat(item.documentTitle()).isEqualTo("Document title");
        assertThat(item.read()).isFalse();
    }

    @Test
    void listAllUsesUnfilteredQuery() {
        User recipient = user();
        Notification notification = notification(recipient, null);
        when(userRepository.findById(recipient.getId())).thenReturn(Optional.of(recipient));
        when(notificationRepository.findByUser(eq(recipient), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(notification), PageRequest.of(0, 20), 1));

        PageResponse<NotificationResponse> page = service.list(
                recipient.getId(), false, PageRequest.of(0, 20));

        assertThat(page.content()).hasSize(1);
        assertThat(page.content().get(0).documentId()).isNull();
        verify(notificationRepository, never()).findByUserAndReadAtIsNull(any(), any());
    }

    @Test
    void markReadSetsReadAtForOwner() {
        User recipient = user();
        Notification notification = notification(recipient, null);
        when(notificationRepository.findById(notification.getId())).thenReturn(Optional.of(notification));

        service.markRead(notification.getId(), recipient.getId());

        assertThat(notification.getReadAt()).isNotNull();
        verify(notificationRepository).save(notification);
    }

    @Test
    void markReadIsNotFoundForAnotherUsersNotification() {
        User owner = user();
        User other = user();
        Notification notification = notification(owner, null);
        when(notificationRepository.findById(notification.getId())).thenReturn(Optional.of(notification));

        assertThatThrownBy(() -> service.markRead(notification.getId(), other.getId()))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Notification not found");

        assertThat(notification.getReadAt()).isNull();
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void markAllReadUpdatesOnlyCallersUnreadNotifications() {
        User recipient = user();
        when(userRepository.findById(recipient.getId())).thenReturn(Optional.of(recipient));

        service.markAllRead(recipient.getId());

        verify(notificationRepository).markAllReadForUser(eq(recipient), any(OffsetDateTime.class));
    }

    private static User user() {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("user@example.test");
        user.setFullName("Test User");
        user.setRole(UserRole.PROSECUTOR);
        user.setStatus(UserStatus.ACTIVE);
        return user;
    }

    private static Document document() {
        Document document = new Document();
        document.setId(UUID.randomUUID());
        document.setTitle("Document title");
        return document;
    }

    private static Notification notification(User recipient, Document document) {
        Notification notification = new Notification();
        notification.setId(UUID.randomUUID());
        notification.setUser(recipient);
        notification.setType("DOCUMENT_SHARED");
        notification.setMessage("Shared with you");
        notification.setDocument(document);
        notification.setCreatedAt(OffsetDateTime.now(ZoneOffset.UTC));
        return notification;
    }
}
