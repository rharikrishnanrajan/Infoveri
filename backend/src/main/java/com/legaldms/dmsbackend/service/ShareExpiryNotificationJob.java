package com.legaldms.dmsbackend.service;

import com.legaldms.dmsbackend.domain.Document;
import com.legaldms.dmsbackend.domain.DocumentShare;
import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.repository.DocumentShareRepository;
import com.legaldms.dmsbackend.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

/**
 * Periodic job that notifies recipients of active shares expiring within the
 * next 24 hours. A share produces at most one expiring notice per share
 * lifetime, even though the job runs more than once inside the 24h window.
 */
@Service
public class ShareExpiryNotificationJob {

    private static final Logger log = LoggerFactory.getLogger(ShareExpiryNotificationJob.class);

    static final Duration NOTICE_WINDOW = Duration.ofHours(24);

    private final DocumentShareRepository documentShareRepository;
    private final NotificationRepository notificationRepository;
    private final NotificationService notificationService;

    public ShareExpiryNotificationJob(DocumentShareRepository documentShareRepository,
                                      NotificationRepository notificationRepository,
                                      NotificationService notificationService) {
        this.documentShareRepository = documentShareRepository;
        this.notificationRepository = notificationRepository;
        this.notificationService = notificationService;
    }

    @Scheduled(fixedDelayString = "${app.jobs.share-expiry.fixed-delay-ms:3600000}",
            initialDelayString = "${app.jobs.share-expiry.initial-delay-ms:60000}")
    @Transactional
    public void run() {
        int created = notifyExpiringShares(OffsetDateTime.now(ZoneOffset.UTC));
        if (created > 0) {
            log.info("Share expiry notices created: count={}", created);
        }
    }

    @Transactional
    public int notifyExpiringShares(OffsetDateTime now) {
        OffsetDateTime threshold = now.plus(NOTICE_WINDOW);
        List<DocumentShare> shares = documentShareRepository
                .findByRevokedAtIsNullAndExpiresAtIsNotNullAndExpiresAtAfterAndExpiresAtBefore(now, threshold);

        int created = 0;
        for (DocumentShare share : shares) {
            User recipient = share.getSharedWith();
            Document document = share.getDocument();
            if (recipient == null || document == null) {
                continue;
            }
            OffsetDateTime since = share.getCreatedAt() != null
                    ? share.getCreatedAt()
                    : now.minusDays(1);
            boolean alreadyNotified = notificationRepository
                    .existsByUserAndTypeAndDocumentAndCreatedAtGreaterThanEqual(
                            recipient, NotificationService.TYPE_SHARE_EXPIRING, document, since);
            if (alreadyNotified) {
                continue;
            }
            notificationService.create(recipient, NotificationService.TYPE_SHARE_EXPIRING,
                    "Your access to document \"" + document.getTitle()
                            + "\" expires in less than 24 hours",
                    document);
            created++;
        }
        return created;
    }
}
