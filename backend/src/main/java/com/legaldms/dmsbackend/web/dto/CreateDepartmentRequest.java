package com.legaldms.dmsbackend.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateDepartmentRequest(
        @NotBlank(message = "Department name is required")
        @Size(max = 255, message = "Department name must be at most 255 characters")
        String name
) {
}
