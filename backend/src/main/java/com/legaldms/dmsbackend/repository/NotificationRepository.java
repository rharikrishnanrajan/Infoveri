package com.legaldms.dmsbackend.repository;

import com.legaldms.dmsbackend.domain.Document;
import com.legaldms.dmsbackend.domain.Notification;
import com.legaldms.dmsbackend.domain.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.UUID;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    Page<Notification> findByUserAndReadAtIsNull(User user, Pageable pageable);

    Page<Notification> findByUser(User user, Pageable pageable);

    long countByUserAndReadAtIsNull(User user);

    boolean existsByUserAndTypeAndDocumentAndCreatedAtGreaterThanEqual(
            User user, String type, Document document, OffsetDateTime createdAt);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Notification n SET n.readAt = :readAt WHERE n.user = :user AND n.readAt IS NULL")
    int markAllReadForUser(@Param("user") User user, @Param("readAt") OffsetDateTime readAt);
}