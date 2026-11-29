package com.labslot.domain;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.labslot.exception.RuleException;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * A college. Its status moves only through the methods below (D-25):
 * <pre>
 *   PENDING ──approve──▶ ACTIVE ──suspend──▶ SUSPENDED
 *      │                   ▲                     │
 *    reject                └─────reactivate──────┘
 *      ▼
 *   REJECTED ──approve──▶ ACTIVE
 * </pre>
 */
@Entity
@Table(name = "colleges")
public class College extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 150)
    private String location;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private CollegeStatus status;

    protected College() {
        // for JPA
    }

    /** A college added by the main admin: active straight away. */
    public College(String name, String location) {
        this(name, location, CollegeStatus.ACTIVE);
    }

    private College(String name, String location, CollegeStatus status) {
        this.name = name.trim();
        this.location = location.trim();
        this.status = status;
    }

    /** A college that registered itself: waits for the main admin (D-25). */
    public static College pending(String name, String location) {
        return new College(name, location, CollegeStatus.PENDING);
    }

    public void approve() {
        require(status == CollegeStatus.PENDING || status == CollegeStatus.REJECTED, "approved");
        status = CollegeStatus.ACTIVE;
    }

    public void reject() {
        require(status == CollegeStatus.PENDING, "rejected");
        status = CollegeStatus.REJECTED;
    }

    public void suspend() {
        require(status == CollegeStatus.ACTIVE, "suspended");
        status = CollegeStatus.SUSPENDED;
    }

    public void reactivate() {
        require(status == CollegeStatus.SUSPENDED, "reactivated");
        status = CollegeStatus.ACTIVE;
    }

    private void require(boolean allowed, String action) {
        if (!allowed) {
            throw new RuleException(name + " is " + status.name().toLowerCase() + ", so it can't be " + action + ".");
        }
    }

    public boolean isActive() {
        return status == CollegeStatus.ACTIVE;
    }

    @Override
    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getLocation() {
        return location;
    }

    public CollegeStatus getStatus() {
        return status;
    }
}
