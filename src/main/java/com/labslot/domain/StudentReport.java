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

/**
 * A college's report about a student, tied to one booking at that college's lab (D-28, R17).
 * OPEN until the main admin reviews it: ACTION_TAKEN (a block followed) or DISMISSED.
 */
@Entity
@Table(name = "student_reports")
public class StudentReport extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private AppUser student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "college_id", nullable = false)
    private College college;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reported_by", nullable = false)
    private AppUser reportedBy;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 30)
    private ReportCategory category;

    @Column(nullable = false, length = 1000)
    private String description;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private ReportStatus status;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private AppUser reviewedBy;

    @Column(name = "admin_note", length = 500)
    private String adminNote;

    protected StudentReport() {
        // for JPA
    }

    /** ReportService checks rule R17 (own lab, approved, session started) before calling this. */
    public static StudentReport file(Booking booking, AppUser collegeAccount, ReportCategory category,
            String description, LocalDateTime now) {
        if (!collegeAccount.isCollege()) {
            throw new IllegalArgumentException("Only college accounts can report students");
        }
        StudentReport report = new StudentReport();
        report.booking = Objects.requireNonNull(booking, "booking");
        report.student = booking.getStudent();
        report.college = collegeAccount.getHomeCollege();
        report.reportedBy = collegeAccount;
        report.category = Objects.requireNonNull(category, "category");
        report.description = description.trim();
        report.status = ReportStatus.OPEN;
        report.createdAt = now;
        return report;
    }

    /** The main admin looked at it and decided no action is needed. */
    public void dismiss(AppUser admin, String note, LocalDateTime now) {
        review(admin, note, now);
        status = ReportStatus.DISMISSED;
    }

    /** The main admin blocked the student because of this report. */
    public void markActionTaken(AppUser admin, String note, LocalDateTime now) {
        review(admin, note, now);
        status = ReportStatus.ACTION_TAKEN;
    }

    private void review(AppUser admin, String note, LocalDateTime now) {
        if (admin == null || !admin.isAdmin()) {
            throw new IllegalArgumentException("Only the main admin reviews reports");
        }
        if (status != ReportStatus.OPEN) {
            throw new RuleException("This report was already reviewed.");
        }
        reviewedBy = admin;
        reviewedAt = now;
        adminNote = note == null || note.isBlank() ? null : note.trim();
    }

    @Override
    public Long getId() {
        return id;
    }

    public Booking getBooking() {
        return booking;
    }

    public AppUser getStudent() {
        return student;
    }

    public College getCollege() {
        return college;
    }

    public AppUser getReportedBy() {
        return reportedBy;
    }

    public ReportCategory getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public ReportStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getReviewedAt() {
        return reviewedAt;
    }

    public AppUser getReviewedBy() {
        return reviewedBy;
    }

    public String getAdminNote() {
        return adminNote;
    }
}
