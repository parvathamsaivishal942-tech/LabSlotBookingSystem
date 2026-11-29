package com.labslot.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.labslot.domain.College;
import com.labslot.domain.CollegeStatus;

public interface CollegeRepository extends JpaRepository<College, Long> {

    List<College> findAllByOrderByNameAsc();

    /** For example every ACTIVE college, for the student registration dropdown (R12). */
    List<College> findByStatusOrderByNameAsc(CollegeStatus status);

    /** Every college with this status except the student's own (R1, R12). */
    List<College> findByStatusAndIdNotOrderByNameAsc(CollegeStatus status, Long excludedCollegeId);

    long countByStatus(CollegeStatus status);

    boolean existsByNameIgnoreCase(String name);
}
