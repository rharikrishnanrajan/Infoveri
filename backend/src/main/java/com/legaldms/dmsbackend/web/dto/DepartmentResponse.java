package com.legaldms.dmsbackend.web.dto;

import com.legaldms.dmsbackend.domain.Department;

import java.time.OffsetDateTime;
import java.util.UUID;

public record DepartmentResponse(UUID id, String name, OffsetDateTime createdAt) {
    public static DepartmentResponse from(Department department) {
        return new DepartmentResponse(department.getId(), department.getName(), department.getCreatedAt());
    }
}
