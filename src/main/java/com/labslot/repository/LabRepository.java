package com.labslot.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.labslot.domain.Lab;

public interface LabRepository extends JpaRepository<Lab, Long> {

    List<Lab> findByCollegeIdOrderByNameAsc(Long collegeId);

    /** For the admin's lab list: loads each lab's college in the same query. */
    @EntityGraph(attributePaths = "college")
    List<Lab> findAllByOrderByCollegeNameAscNameAsc();

    boolean existsByCollegeIdAndNameIgnoreCase(Long collegeId, String name);

    long countByCollegeId(Long collegeId);

    /** One lab with its college loaded, for page headers and the "own college" check. */
    @EntityGraph(attributePaths = "college")
    Optional<Lab> findWithCollegeById(Long id);
}
