package com.legaldms.dmsbackend.repository;

import com.legaldms.dmsbackend.domain.Case;
import com.legaldms.dmsbackend.domain.Document;
import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.domain.enums.ApprovalStatus;
import com.legaldms.dmsbackend.domain.enums.ClassificationLevel;
import com.legaldms.dmsbackend.domain.enums.DocumentType;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DocumentRepository extends JpaRepository<Document, UUID> {

    List<Document> findByCaseEntity(Case caseEntity);

    Page<Document> findByCaseEntity(Case caseEntity, Pageable pageable);

    Page<Document> findByCaseEntityAndClassificationNot(
            Case caseEntity, ClassificationLevel classification, Pageable pageable);

    long countByCaseEntity(Case caseEntity);

    List<Document> findByCaseEntityOrderByCreatedAtDesc(Case caseEntity);

    Optional<Document> findByIdAndCaseEntity(UUID id, Case caseEntity);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM Document d WHERE d.id = :id")
    Optional<Document> findByIdForUpdate(@Param("id") UUID id);

    Page<Document> findByCaseEntityAndDocTypeAndClassificationAndApprovalStatus(
            Case caseEntity, DocumentType docType, ClassificationLevel classification, ApprovalStatus approvalStatus, Pageable pageable);

    Page<Document> findByCreatedBy(User user, Pageable pageable);

    boolean existsByCaseEntityAndId(Case caseEntity, UUID id);
}