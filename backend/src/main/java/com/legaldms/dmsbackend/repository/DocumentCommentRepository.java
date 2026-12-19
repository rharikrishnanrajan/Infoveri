package com.legaldms.dmsbackend.repository;

import com.legaldms.dmsbackend.domain.Document;
import com.legaldms.dmsbackend.domain.DocumentComment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface DocumentCommentRepository extends JpaRepository<DocumentComment, UUID> {

    Page<DocumentComment> findByDocument(Document document, Pageable pageable);

    List<DocumentComment> findByDocumentOrderByCreatedAtAsc(Document document);

    long countByDocument(Document document);
}