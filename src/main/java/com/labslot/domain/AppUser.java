package com.labslot.domain;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Objects;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * A person who can log in: a STUDENT (belongs to a home college) or an ADMIN (manages every college, D-14).
 * Students and admins share one table (D-07).
 */
@Entity
@Table(name = "users")
public class AppUser extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 150)
    private String email;

    /** BCrypt hash, never the password itself (S1). */
    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Role role;

    /** A student's home college, or the college a COLLEGE account manages. Empty for the main admin. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "home_college_id")
    private College homeCollege;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected AppUser() {
        // for JPA
    }

    private AppUser(String name, String email, String passwordHash, Role role, College homeCollege) {
        this.name = name.trim();
        this.email = normaliseEmail(email);
        this.passwordHash = Objects.requireNonNull(passwordHash, "passwordHash");
        this.role = role;
        this.homeCollege = homeCollege;
        this.createdAt = LocalDateTime.now();
    }

    public static AppUser student(String name, String email, String passwordHash, College homeCollege) {
        return new AppUser(name, email, passwordHash, Role.STUDENT,
                Objects.requireNonNull(homeCollege, "A student needs a home college"));
    }

    public static AppUser admin(String name, String email, String passwordHash) {
        return new AppUser(name, email, passwordHash, Role.ADMIN, null);
    }

    /** A college's account (D-23). Its college is stored in the same column as a student's home college. */
    public static AppUser collegeAccount(String contactName, String email, String passwordHash, College college) {
        return new AppUser(contactName, email, passwordHash, Role.COLLEGE,
                Objects.requireNonNull(college, "A college account needs a college"));
    }

    /** Emails are stored trimmed and in lower case, so "Priya@CMR.edu " and "priya@cmr.edu" are the same account. */
    public static String normaliseEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public boolean isStudent() {
        return role == Role.STUDENT;
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    public boolean isCollege() {
        return role == Role.COLLEGE;
    }

    @Override
    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public College getHomeCollege() {
        return homeCollege;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
