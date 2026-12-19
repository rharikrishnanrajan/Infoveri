package com.legaldms.dmsbackend.repository;

import com.legaldms.dmsbackend.domain.Case;
import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.domain.enums.CaseStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CaseRepository extends JpaRepository<Case, UUID>, JpaSpecificationExecutor<Case> {

    Optional<Case> findByCaseNumber(String caseNumber);

    boolean existsByCaseNumber(String caseNumber);

    List<Case> findByLeadOfficer(User leadOfficer);

    List<Case> findByStatus(CaseStatus status);

    Page<Case> findByCaseNumberContainingIgnoreCaseOrTitleContainingIgnoreCaseOrDescriptionContainingIgnoreCase(
            String caseNumber, String title, String description, Pageable pageable);

    Page<Case> findByCaseNumberContainingIgnoreCaseOrTitleContainingIgnoreCaseOrDescriptionContainingIgnoreCaseAndStatus(
            String caseNumber, String title, String description, CaseStatus status, Pageable pageable);
}