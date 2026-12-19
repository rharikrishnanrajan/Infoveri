package com.legaldms.dmsbackend.repository;

import com.legaldms.dmsbackend.domain.Document;
import com.legaldms.dmsbackend.domain.DocumentVersion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DocumentVersionRepository extends JpaRepository<DocumentVersion, UUID> {

    List<DocumentVersion> findByDocumentOrderByVersionNoDesc(Document document);

    Optional<DocumentVersion> findByDocumentAndVersionNo(Document document, Integer versionNo);

    Optional<DocumentVersion> findByStoragePath(String storagePath);

    Page<DocumentVersion> findByDocument(Document document, Pageable pageable);

    Optional<DocumentVersion> findFirstByDocumentOrderByVersionNoDesc(Document document);
}