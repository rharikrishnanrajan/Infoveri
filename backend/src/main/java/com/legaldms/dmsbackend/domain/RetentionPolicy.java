package com.legaldms.dmsbackend.domain;

import com.legaldms.dmsbackend.domain.enums.DocumentType;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "retention_policies", schema = "public")
public class RetentionPolicy {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    @JdbcTypeCode(SqlTypes.UUID)
    private UUID id;

    @Column(name = "name", nullable = false, unique = true, length = 255)
    private String name;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "applies_to", columnDefinition = "document_type[]")
    private List<DocumentType> appliesTo;

    @Column(name = "retention_years")
    private Integer retentionYears;

    @Column(name = "keep_until_case_closed", nullable = false)
    private Boolean keepUntilCaseClosed = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    public RetentionPolicy() {}

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public List<DocumentType> getAppliesTo() {
        return appliesTo;
    }

    public void setAppliesTo(List<DocumentType> appliesTo) {
        this.appliesTo = appliesTo;
    }

    public Integer getRetentionYears() {
        return retentionYears;
    }

    public void setRetentionYears(Integer retentionYears) {
        this.retentionYears = retentionYears;
    }

    public Boolean getKeepUntilCaseClosed() {
        return keepUntilCaseClosed;
    }

    public void setKeepUntilCaseClosed(Boolean keepUntilCaseClosed) {
        this.keepUntilCaseClosed = keepUntilCaseClosed;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (createdAt == null) {
            createdAt = OffsetDateTime.now();
        }
        if (keepUntilCaseClosed == null) {
            keepUntilCaseClosed = false;
        }
    }
}