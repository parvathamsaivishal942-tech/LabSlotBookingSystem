package com.labslot.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.labslot.domain.AppUser;
import com.labslot.domain.Role;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    /** Emails are stored in lower case (AppUser.normaliseEmail), so pass a normalised email. */
    @EntityGraph(attributePaths = "homeCollege")
    Optional<AppUser> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByRole(Role role);

    /** For example every COLLEGE account with its college, for the admin's college list. */
    @EntityGraph(attributePaths = "homeCollege")
    List<AppUser> findByRole(Role role);
}
