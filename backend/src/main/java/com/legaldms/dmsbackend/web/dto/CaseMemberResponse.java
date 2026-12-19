package com.legaldms.dmsbackend.web.dto;

import com.legaldms.dmsbackend.domain.CaseMember;
import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.domain.enums.AccessLevel;
import com.legaldms.dmsbackend.domain.enums.UserRole;

import java.time.OffsetDateTime;
import java.util.UUID;

public record CaseMemberResponse(
        UUID userId,
        String fullName,
        String email,
        UserRole role,
        AccessLevel access,
        UserRef addedBy,
        OffsetDateTime addedAt
) {
    public static CaseMemberResponse from(CaseMember member) {
        User user = member.getUser();
        User addedBy = member.getAddedBy();
        return new CaseMemberResponse(
                user != null ? user.getId() : null,
                user != null ? user.getFullName() : null,
                user != null ? user.getEmail() : null,
                user != null ? user.getRole() : null,
                member.getAccess(),
                addedBy != null ? new UserRef(addedBy.getId(), addedBy.getFullName()) : null,
                member.getAddedAt()
        );
    }
}
