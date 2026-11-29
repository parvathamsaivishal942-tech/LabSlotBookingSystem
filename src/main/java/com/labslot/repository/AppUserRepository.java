package com.labslot.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.labslot.domain.AppUser;
import com.labslot.domain.Role;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    /** Emails are stored in lower case (AppUser.normaliseEmail), so pass a normalised email. */
    Optional<AppUser> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByRole(Role role);
}
