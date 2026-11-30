package com.labslot.domain;

import java.time.LocalDateTime;
import java.util.Objects;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.labslot.exception.RuleException;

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

@Entity
@Table(name = "labs")
public class Lab extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "college_id", nullable = false)
    private College college;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false)
    private int capacity;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private LabStatus status;

    @Column(name = "archived_at")
    private LocalDateTime archivedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "archived_by")
    private AppUser archivedBy;

    protected Lab() {
        // for JPA
    }

    public Lab(College college, String name, int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("A lab needs at least 1 seat");
        }
        this.college = Objects.requireNonNull(college, "college");
        this.name = name.trim();
        this.capacity = capacity;
        this.status = LabStatus.ACTIVE;
    }

    /**
     * Hide the lab from students and stop new bookings (R15). LabRemovalService cancels its upcoming
     * bookings in the same transaction. Past bookings stay, pointing at this archived lab.
     */
    public void archive(AppUser by, LocalDateTime now) {
        if (status == LabStatus.ARCHIVED) {
            throw new RuleException(name + " was already removed.");
        }
        status = LabStatus.ARCHIVED;
        archivedBy = Objects.requireNonNull(by, "by");
        archivedAt = now;
    }

    public boolean isActive() {
        return status == LabStatus.ACTIVE;
    }

    @Override
    public Long getId() {
        return id;
    }

    public College getCollege() {
        return college;
    }

    public String getName() {
        return name;
    }

    public int getCapacity() {
        return capacity;
    }

    public LabStatus getStatus() {
        return status;
    }

    public LocalDateTime getArchivedAt() {
        return archivedAt;
    }

    public AppUser getArchivedBy() {
        return archivedBy;
    }
}
