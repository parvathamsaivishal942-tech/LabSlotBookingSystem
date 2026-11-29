package com.labslot.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.labslot.domain.College;

public interface CollegeRepository extends JpaRepository<College, Long> {

    List<College> findAllByOrderByNameAsc();

    /** Every college except the student's own (rule R1). */
    List<College> findByIdNotOrderByNameAsc(Long excludedCollegeId);

    boolean existsByNameIgnoreCase(String name);
}
