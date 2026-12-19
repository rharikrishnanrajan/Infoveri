package com.legaldms.dmsbackend.web.dto;

import com.legaldms.dmsbackend.domain.DocumentComment;
import com.legaldms.dmsbackend.domain.User;

import java.time.OffsetDateTime;
import java.util.UUID;

public record CommentResponse(
        UUID id,
        UUID documentId,
        String body,
        UserRef author,
        OffsetDateTime createdAt
) {
    public static CommentResponse from(DocumentComment comment) {
        User author = comment.getUser();
        return new CommentResponse(
                comment.getId(),
                comment.getDocument() != null ? comment.getDocument().getId() : null,
                comment.getBody(),
                author != null ? new UserRef(author.getId(), author.getFullName()) : null,
                comment.getCreatedAt()
        );
    }
}
