package com.legaldms.dmsbackend.service;

import com.legaldms.dmsbackend.domain.AuditLog;
import com.legaldms.dmsbackend.repository.AuditLogRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
public class LegalAcceptanceService {

    private final AuditLogRepository auditLogRepository;
    private final AuditService auditService;
    private final String currentTermsVersion;
    private final String currentPrivacyVersion;

    public LegalAcceptanceService(AuditLogRepository auditLogRepository,
                                  AuditService auditService,
                                  @Value("${app.legal.terms-version}") String termsVersion,
                                  @Value("${app.legal.privacy-version}") String privacyVersion) {
        this.auditLogRepository = auditLogRepository;
        this.auditService = auditService;
        this.currentTermsVersion = termsVersion;
        this.currentPrivacyVersion = privacyVersion;
    }

    public boolean hasAcceptedCurrentVersions(UUID userId) {
        return matchingAcceptance(userId).isPresent();
    }

    public record StatusResponse(
            String termsVersion,
            String privacyVersion,
            boolean accepted,
            OffsetDateTime acceptedAt
    ) {}

    public StatusResponse getStatus(UUID userId) {
        Optional<AuditLog> latest = matchingAcceptance(userId);
        if (latest.isPresent()) {
            return new StatusResponse(
                    currentTermsVersion,
                    currentPrivacyVersion,
                    true,
                    latest.get().getOccurredAt()
            );
        }
        return new StatusResponse(currentTermsVersion, currentPrivacyVersion, false, null);
    }

    private Optional<AuditLog> matchingAcceptance(UUID userId) {
        List<AuditLog> acceptances =
                auditLogRepository.findByUserIdAndActionOrderByOccurredAtDesc(userId, "TERMS_ACCEPTED");
        return acceptances.stream()
                .filter(a -> {
                    Map<String, Object> details = a.getDetails();
                    if (details == null) {
                        return false;
                    }
                    return Objects.equals(currentTermsVersion, details.get("termsVersion"))
                            && Objects.equals(currentPrivacyVersion, details.get("privacyVersion"));
                })
                .findFirst();
    }

    @Transactional
    public void accept(UUID userId, String termsVersion, String privacyVersion, String userEmail, String ipAddress) {
        if (!Objects.equals(currentTermsVersion, termsVersion)
                || !Objects.equals(currentPrivacyVersion, privacyVersion)) {
            throw new IllegalArgumentException("Can only accept current versions");
        }

        if (hasAcceptedCurrentVersions(userId)) {
            return;
        }

        auditService.log(AuditService.Action.TERMS_ACCEPTED,
                userId,
                userEmail,
                "USER",
                userId,
                null,
                Map.of("termsVersion", termsVersion, "privacyVersion", privacyVersion),
                ipAddress);
    }
}
