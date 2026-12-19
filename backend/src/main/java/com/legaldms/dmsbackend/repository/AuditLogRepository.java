package com.legaldms.dmsbackend.repository;

import com.legaldms.dmsbackend.domain.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long>, JpaSpecificationExecutor<AuditLog> {

    Page<AuditLog> findByUserIdAndActionAndCaseIdAndOccurredAtBetween(
            UUID userId, String action, UUID caseId, OffsetDateTime from, OffsetDateTime to, Pageable pageable);

    List<AuditLog> findByUserIdAndActionOrderByOccurredAtDesc(UUID userId, String action);

    List<AuditLog> findByEntityTypeAndEntityIdOrderByOccurredAtAsc(String entityType, UUID entityId);

    /**
     * All events tied to one document: direct DOCUMENT rows plus approval,
     * legal-hold and other rows whose safe details carry its documentId.
     */
    @Query(value = """
            SELECT a.* FROM audit_log a
            WHERE (a.entity_type = 'DOCUMENT' AND a.entity_id = :documentId)
               OR a.details ->> 'documentId' = :documentIdText
            ORDER BY a.occurred_at ASC, a.id ASC
            """, nativeQuery = true)
    List<AuditLog> findDocumentCustodyEntries(@Param("documentId") UUID documentId,
                                              @Param("documentIdText") String documentIdText);
}