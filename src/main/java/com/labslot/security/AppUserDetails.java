package com.labslot.security;

import java.io.Serial;
import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.labslot.domain.AppUser;
import com.labslot.domain.Role;

/**
 * The logged-in person, as Spring Security keeps them in the session.
 * Controllers get it with {@code @AuthenticationPrincipal AppUserDetails me}.
 * It holds a copy of a few fields, not the entity, so it is safe to keep between requests.
 */
public class AppUserDetails implements UserDetails {

    @Serial
    private static final long serialVersionUID = 2L;

    private final Long id;
    private final String email;
    private final String displayName;
    private final String passwordHash;
    private final Role role;
    /** The student's home college or the college a COLLEGE account manages. Null for the main admin. */
    private final Long collegeId;
    /** False for a college account whose college isn't ACTIVE yet (R12, D-25). */
    private final boolean enabled;

    /** The user's homeCollege must be loaded (AppUserDetailsService does this). */
    public AppUserDetails(AppUser user) {
        this.id = user.getId();
        this.email = user.getEmail();
        this.displayName = user.getName();
        this.passwordHash = user.getPasswordHash();
        this.role = user.getRole();
        this.collegeId = user.getHomeCollege() == null ? null : user.getHomeCollege().getId();
        this.enabled = !user.isCollege() || user.getHomeCollege().isActive();
    }

    public Long getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Role getRole() {
        return role;
    }

    public Long getCollegeId() {
        return collegeId;
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    /** Spring Security calls the login name "username". Ours is the email address (D-16). */
    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }
}
