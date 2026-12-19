package com.legaldms.dmsbackend.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

@Embeddable
public class CaseMemberId implements Serializable {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "case_id", nullable = false)
    private Case caseEntity;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User userEntity;

    public CaseMemberId() {}

    public CaseMemberId(Case caseEntity, User userEntity) {
        this.caseEntity = caseEntity;
        this.userEntity = userEntity;
    }

    public Case getCaseEntity() {
        return caseEntity;
    }

    public void setCaseEntity(Case caseEntity) {
        this.caseEntity = caseEntity;
    }

    public User getUserEntity() {
        return userEntity;
    }

    public void setUserEntity(User userEntity) {
        this.userEntity = userEntity;
    }

    @Transient
    public UUID getCaseId() {
        return caseEntity != null ? caseEntity.getId() : null;
    }

    @Transient
    public UUID getUserId() {
        return userEntity != null ? userEntity.getId() : null;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CaseMemberId that)) return false;
        return Objects.equals(getCaseId(), that.getCaseId())
                && Objects.equals(getUserId(), that.getUserId());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getCaseId(), getUserId());
    }
}