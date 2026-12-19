package com.legaldms.dmsbackend.service;

import com.legaldms.dmsbackend.domain.Case;
import com.legaldms.dmsbackend.domain.Document;
import com.legaldms.dmsbackend.domain.DocumentComment;
import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.domain.enums.UserRole;
import com.legaldms.dmsbackend.domain.enums.UserStatus;
import com.legaldms.dmsbackend.repository.DocumentCommentRepository;
import com.legaldms.dmsbackend.repository.DocumentRepository;
import com.legaldms.dmsbackend.repository.UserRepository;
import com.legaldms.dmsbackend.security.AccessPolicy;
import com.legaldms.dmsbackend.security.UserPrincipal;
import com.legaldms.dmsbackend.web.dto.CommentResponse;
import com.legaldms.dmsbackend.web.dto.CreateCommentRequest;
import com.legaldms.dmsbackend.web.dto.PageResponse;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CommentServiceTest {

    private static final String IP = "127.0.0.1";

    private DocumentCommentRepository commentRepository;
    private DocumentRepository documentRepository;
    private UserRepository userRepository;
    private AccessPolicy accessPolicy;
    private AuditService auditService;
    private CommentService service;

    @BeforeEach
    void setUp() {
        commentRepository = mock(DocumentCommentRepository.class);
        documentRepository = mock(DocumentRepository.class);
        userRepository = mock(UserRepository.class);
        accessPolicy = mock(AccessPolicy.class);
        auditService = mock(AuditService.class);
        service = new CommentService(commentRepository, documentRepository, userRepository,
                accessPolicy, auditService);
    }

    @Test
    void createTrimsBodyPersistsAndAudits() {
        User user = user();
        Case caseEntity = caseEntity();
        Document document = document(caseEntity);
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));
        when(accessPolicy.canAccessDocument(user, document)).thenReturn(true);
        when(accessPolicy.canCommentOnDocument(user, document)).thenReturn(true);
        when(commentRepository.saveAndFlush(any(DocumentComment.class))).thenAnswer(inv -> {
            DocumentComment comment = inv.getArgument(0);
            comment.setId(UUID.randomUUID());
            if (comment.getCreatedAt() == null) {
                comment.setCreatedAt(OffsetDateTime.now(ZoneOffset.UTC));
            }
            return comment;
        });

        CommentResponse response = service.create(document.getId(),
                new CreateCommentRequest("  A comment  "), new UserPrincipal(user), IP);

        assertThat(response.body()).isEqualTo("A comment");
        assertThat(response.author().id()).isEqualTo(user.getId());
        assertThat(response.documentId()).isEqualTo(document.getId());
        verify(auditService).log(eq(AuditService.Action.DOCUMENT_COMMENT_ADDED), eq(user.getId()),
                eq(user.getEmail()), eq(document.getId()), eq(caseEntity.getId()), anyMap(), eq(IP));
    }

    @Test
    void viewOnlyUserCannotCommentAndIsAudited() {
        User user = user();
        Case caseEntity = caseEntity();
        Document document = document(caseEntity);
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));
        when(accessPolicy.canAccessDocument(user, document)).thenReturn(true);
        when(accessPolicy.canCommentOnDocument(user, document)).thenReturn(false);

        assertThatThrownBy(() -> service.create(document.getId(),
                new CreateCommentRequest("A comment"), new UserPrincipal(user), IP))
                .isInstanceOf(AccessDeniedException.class);

        verify(commentRepository, never()).saveAndFlush(any());
        verify(auditService).logAccessDenied(user.getId(), user.getEmail(), document.getId(),
                caseEntity.getId(), "DOCUMENT", "Insufficient document access", IP);
    }

    @Test
    void inaccessibleDocumentCommentsAreNotFoundAndAudited() {
        User user = user();
        Case caseEntity = caseEntity();
        Document document = document(caseEntity);
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));
        when(accessPolicy.canAccessDocument(user, document)).thenReturn(false);

        assertThatThrownBy(() -> service.list(document.getId(), PageRequest.of(0, 20),
                new UserPrincipal(user), IP))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Document not found");

        verify(commentRepository, never()).findByDocument(any(), any());
        verify(auditService).logAccessDenied(user.getId(), user.getEmail(), document.getId(),
                caseEntity.getId(), "DOCUMENT", "No access to document", IP);
    }

    @Test
    void listReturnsPagedComments() {
        User user = user();
        Case caseEntity = caseEntity();
        Document document = document(caseEntity);
        DocumentComment comment = new DocumentComment();
        comment.setId(UUID.randomUUID());
        comment.setDocument(document);
        comment.setUser(user);
        comment.setBody("Existing comment");
        comment.setCreatedAt(OffsetDateTime.now(ZoneOffset.UTC));
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));
        when(accessPolicy.canAccessDocument(user, document)).thenReturn(true);
        when(commentRepository.findByDocument(eq(document), any()))
                .thenReturn(new PageImpl<>(List.of(comment), PageRequest.of(0, 20), 1));

        PageResponse<CommentResponse> page = service.list(document.getId(), PageRequest.of(0, 20),
                new UserPrincipal(user), IP);

        assertThat(page.totalElements()).isEqualTo(1);
        assertThat(page.content()).extracting(CommentResponse::body).containsExactly("Existing comment");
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

    private static Case caseEntity() {
        Case caseEntity = new Case();
        caseEntity.setId(UUID.randomUUID());
        caseEntity.setCaseNumber("CASE-1");
        return caseEntity;
    }

    private static Document document(Case caseEntity) {
        Document document = new Document();
        document.setId(UUID.randomUUID());
        document.setCaseEntity(caseEntity);
        document.setTitle("Document title");
        return document;
    }
}
