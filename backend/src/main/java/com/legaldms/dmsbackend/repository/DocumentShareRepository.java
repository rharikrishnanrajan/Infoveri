package com.legaldms.dmsbackend.repository;

import com.legaldms.dmsbackend.domain.Document;
import com.legaldms.dmsbackend.domain.DocumentShare;
import com.legaldms.dmsbackend.domain.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DocumentShareRepository extends JpaRepository<DocumentShare, UUID> {

    List<DocumentShare> findByDocument(Document document);

    Optional<DocumentShare> findByDocumentAndSharedWith(Document document, User sharedWith);

    List<DocumentShare> findBySharedWithAndRevokedAtIsNull(User user);

    Page<DocumentShare> findBySharedWithAndRevokedAtIsNull(User user, Pageable pageable);

    List<DocumentShare> findByDocumentAndRevokedAtIsNull(Document document);

    List<DocumentShare> findBySharedWithAndRevokedAtIsNullAndExpiresAtBefore(User user, OffsetDateTime threshold);

    List<DocumentShare> findByRevokedAtIsNullAndExpiresAtIsNotNullAndExpiresAtAfterAndExpiresAtBefore(
            OffsetDateTime after, OffsetDateTime before);

    @Query("SELECT ds FROM DocumentShare ds WHERE ds.document = :document AND ds.revokedAt IS NULL AND (ds.expiresAt IS NULL OR ds.expiresAt > :now)")
    List<DocumentShare> findActiveSharesForDocument(@Param("document") Document document, @Param("now") OffsetDateTime now);

    @Query("SELECT ds FROM DocumentShare ds WHERE ds.sharedWith = :user AND ds.revokedAt IS NULL AND (ds.expiresAt IS NULL OR ds.expiresAt > :now)")
    Page<DocumentShare> findActiveSharesForUser(@Param("user") User user,
                                                @Param("now") OffsetDateTime now,
                                                Pageable pageable);

    List<DocumentShare> findByDocumentAndRevokedAtIsNullOrderByCreatedAtDesc(Document document);
}