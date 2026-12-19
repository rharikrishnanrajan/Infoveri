package com.legaldms.dmsbackend.repository;

import com.legaldms.dmsbackend.domain.Department;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface DepartmentRepository extends JpaRepository<Department, UUID> {

    Optional<Department> findByName(String name);

    boolean existsByNameIgnoreCase(String name);

    @Query("SELECT d FROM Department d ORDER BY d.name ASC")
    java.util.List<Department> findAllByOrderByNameAsc();
}