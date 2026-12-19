package com.legaldms.dmsbackend.repository;

import com.legaldms.dmsbackend.domain.Approval;
import com.legaldms.dmsbackend.domain.Document;
import com.legaldms.dmsbackend.domain.DocumentVersion;
import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.domain.enums.ApprovalStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ApprovalRepository extends JpaRepository<Approval, UUID> {

    List<Approval> findByDocument(Document document);

    List<Approval> findByDocumentAndVersionOrderByRequestedAtDesc(Document document, DocumentVersion version);

    Page<Approval> findByReviewerAndStatus(User reviewer, ApprovalStatus status, Pageable pageable);

    Page<Approval> findByRequestedBy(User user, Pageable pageable);

    boolean existsByDocumentAndVersionAndStatusIn(
            Document document, DocumentVersion version, List<ApprovalStatus> statuses);

    @Query("SELECT a FROM Approval a WHERE a.status = :status AND (a.reviewer = :user OR a.reviewer IS NULL)")
    List<Approval> findPendingForApprover(@Param("user") User user, @Param("status") ApprovalStatus status);
}
