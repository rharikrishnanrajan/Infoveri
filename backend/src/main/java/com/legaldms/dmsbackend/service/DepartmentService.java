package com.legaldms.dmsbackend.service;

import com.legaldms.dmsbackend.domain.Department;
import com.legaldms.dmsbackend.repository.DepartmentRepository;
import com.legaldms.dmsbackend.web.dto.CreateDepartmentRequest;
import com.legaldms.dmsbackend.web.dto.DepartmentResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class DepartmentService {

    private final DepartmentRepository departmentRepository;

    public DepartmentService(DepartmentRepository departmentRepository) {
        this.departmentRepository = departmentRepository;
    }

    @Transactional(readOnly = true)
    public List<DepartmentResponse> list() {
        return departmentRepository.findAllByOrderByNameAsc().stream()
                .map(DepartmentResponse::from)
                .toList();
    }

    public DepartmentResponse create(CreateDepartmentRequest request) {
        String name = request.name() == null ? "" : request.name().trim();
        if (name.isEmpty()) {
            throw new IllegalArgumentException("Department name must not be blank");
        }
        if (departmentRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Department already exists");
        }
        Department department = new Department();
        department.setName(name);
        return DepartmentResponse.from(departmentRepository.save(department));
    }
}
