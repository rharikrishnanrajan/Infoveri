package com.legaldms.dmsbackend.domain;

import com.legaldms.dmsbackend.domain.enums.AccessLevel;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "case_members", schema = "public")
public class CaseMember {

    @EmbeddedId
    private CaseMemberId id;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "access", nullable = false)
    private AccessLevel access;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "added_by", nullable = false)
    private User addedBy;

    @Column(name = "added_at", nullable = false, updatable = false)
    private OffsetDateTime addedAt;

    // Transient getters for convenience
    @Transient
    public Case getCaseEntity() {
        return id != null ? id.getCaseEntity() : null;
    }

    @Transient
    public User getUser() {
        return id != null ? id.getUserEntity() : null;
    }

    public CaseMember() {}

    public CaseMemberId getId() {
        return id;
    }

    public void setId(CaseMemberId id) {
        this.id = id;
    }

    public AccessLevel getAccess() {
        return access;
    }

    public void setAccess(AccessLevel access) {
        this.access = access;
    }

    public User getAddedBy() {
        return addedBy;
    }

    public void setAddedBy(User addedBy) {
        this.addedBy = addedBy;
    }

    public OffsetDateTime getAddedAt() {
        return addedAt;
    }

    public void setAddedAt(OffsetDateTime addedAt) {
        this.addedAt = addedAt;
    }

    @PrePersist
    protected void onCreate() {
        if (addedAt == null) {
            addedAt = OffsetDateTime.now();
        }
    }
}