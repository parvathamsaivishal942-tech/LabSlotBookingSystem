package com.labslot.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.labslot.domain.AppUser;
import com.labslot.domain.Role;

import jakarta.persistence.LockModeType;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    /** Emails are stored in lower case (AppUser.normaliseEmail), so pass a normalised email. */
    @EntityGraph(attributePaths = "homeCollege")
    Optional<AppUser> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByRole(Role role);

    /**
     * Locks one user row (lock order D-32: the student comes first). Booking and blocking both take this lock,
     * so a student can't book while being blocked, and a double click books once.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from AppUser u where u.id = :id")
    Optional<AppUser> findByIdForUpdate(@Param("id") Long id);

    /** For example every COLLEGE account with its college, for the admin's college list. */
    @EntityGraph(attributePaths = "homeCollege")
    List<AppUser> findByRole(Role role);
}
