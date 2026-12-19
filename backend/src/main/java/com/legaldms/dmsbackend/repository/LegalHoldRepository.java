package com.legaldms.dmsbackend.repository;

import com.legaldms.dmsbackend.domain.Document;
import com.legaldms.dmsbackend.domain.LegalHold;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface LegalHoldRepository extends JpaRepository<LegalHold, UUID> {

    Optional<LegalHold> findByDocumentAndReleasedAtIsNull(Document document);

    List<LegalHold> findByDocument(Document document);

    List<LegalHold> findByReleasedAtIsNull();

    List<LegalHold> findByReleasedAtIsNullOrderByPlacedAtDesc();

    boolean existsByDocumentAndReleasedAtIsNull(Document document);
}