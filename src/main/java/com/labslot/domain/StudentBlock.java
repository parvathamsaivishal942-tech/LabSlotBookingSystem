package com.labslot.domain;

import java.time.LocalDateTime;
import java.util.Objects;

import com.labslot.exception.RuleException;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * The main admin stopped a student from booking (D-28 to D-31). Kept as history even after it ends.
 * Active from startsAt until it's lifted or endsAt passes; no endsAt means "until unblocked" (R20).
 */
@Entity
@Table(name = "student_blocks")
public class StudentBlock extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private AppUser student;

    /** Written by the admin. This is the only text the student sees (R21). */
    @Column(nullable = false, length = 500)
    private String reason;

    @Column(name = "starts_at", nullable = false)
    private LocalDateTime startsAt;

    @Column(name = "ends_at")
    private LocalDateTime endsAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false)
    private AppUser createdBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "report_id")
    private StudentReport report;

    @Column(name = "lifted_at")
    private LocalDateTime liftedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lifted_by")
    private AppUser liftedBy;

    protected StudentBlock() {
        // for JPA
    }

    /**
     * @param endsAt null for "until unblocked"; otherwise must be after now
     * @param report the report that led to it, or null
     */
    public static StudentBlock create(AppUser student, String reason, LocalDateTime now, LocalDateTime endsAt,
            AppUser admin, StudentReport report) {
        if (!student.isStudent()) {
            throw new IllegalArgumentException("Only students can be blocked");
        }
        if (admin == null || !admin.isAdmin()) {
            throw new IllegalArgumentException("Only the main admin can block students");
        }
        if (endsAt != null && !endsAt.isAfter(now)) {
            throw new IllegalArgumentException("A block must end in the future");
        }
        StudentBlock block = new StudentBlock();
        block.student = student;
        block.reason = Objects.requireNonNull(reason, "reason").trim();
        block.startsAt = now;
        block.endsAt = endsAt;
        block.createdBy = admin;
        block.report = report;
        return block;
    }

    /**
     * R20: in force from the moment it's created until lifted or until the end passes.
     * startsAt is deliberately not compared with now: MySQL's TIMESTAMP rounds to whole seconds, which
     * could put startsAt up to half a second in the future and leave a fresh block briefly inactive.
     */
    public boolean isActiveAt(LocalDateTime now) {
        return liftedAt == null && (endsAt == null || now.isBefore(endsAt));
    }

    public void lift(AppUser admin, LocalDateTime now) {
        if (admin == null || !admin.isAdmin()) {
            throw new IllegalArgumentException("Only the main admin can unblock students");
        }
        if (!isActiveAt(now)) {
            throw new RuleException("This block isn't active any more.");
        }
        liftedAt = now;
        liftedBy = admin;
    }

    @Override
    public Long getId() {
        return id;
    }

    public AppUser getStudent() {
        return student;
    }

    public String getReason() {
        return reason;
    }

    public LocalDateTime getStartsAt() {
        return startsAt;
    }

    public LocalDateTime getEndsAt() {
        return endsAt;
    }

    public AppUser getCreatedBy() {
        return createdBy;
    }

    public StudentReport getReport() {
        return report;
    }

    public LocalDateTime getLiftedAt() {
        return liftedAt;
    }
}
