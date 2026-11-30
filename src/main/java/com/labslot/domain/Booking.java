package com.labslot.domain;

import java.time.LocalDateTime;
import java.util.Objects;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.labslot.exception.BookingRuleException;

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
 * A student's request for one seat in one slot.
 *
 * <pre>
 *   (new) ──▶ PENDING ──admin approves──▶ APPROVED
 *               │  │                        │
 *   admin rejects  student cancels   student cancels (before start)
 *               ▼  ▼                        ▼
 *          REJECTED  CANCELLED ◀────────────┘
 * </pre>
 *
 * Every seat change happens here, paired with a status change, so a seat is taken once
 * and returned at most once (rules R4, R5).
 */
@Entity
@Table(name = "bookings")
public class Booking extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private AppUser student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "slot_id", nullable = false)
    private Slot slot;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private BookingStatus status;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "decided_at")
    private LocalDateTime decidedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "decided_by")
    private AppUser decidedBy;

    /** Set when the system cancels the booking (lab removed, student blocked). Null when the student cancels. */
    @Column(name = "cancel_reason", length = 255)
    private String cancelReason;

    protected Booking() {
        // for JPA
    }

    /**
     * Create a PENDING booking and take its seat in the same step.
     * The caller (BookingService) must hold the slot's row lock and have checked rules R1-R3.
     */
    public static Booking pending(AppUser student, Slot slot, LocalDateTime now) {
        Objects.requireNonNull(student, "student");
        Objects.requireNonNull(slot, "slot");
        if (!student.isStudent()) {
            throw new IllegalArgumentException("Only students can book slots");
        }
        slot.takeSeat();
        Booking booking = new Booking();
        booking.student = student;
        booking.slot = slot;
        booking.status = BookingStatus.PENDING;
        booking.createdAt = now;
        return booking;
    }

    /**
     * PENDING → APPROVED by the lab's college (D-24, R14), only before the slot starts (R10).
     * The seat was already taken when the booking was made. BookingService checks the college owns the lab.
     */
    public void approve(AppUser collegeAccount, LocalDateTime now) {
        requirePendingForCollege(collegeAccount);
        if (slot.hasStartedAt(now)) {
            throw new BookingRuleException("This slot has already started, so the request can't be approved. Reject it instead.");
        }
        status = BookingStatus.APPROVED;
        recordDecision(collegeAccount, now);
    }

    /** PENDING → REJECTED by the lab's college (R14), and the seat goes back. */
    public void reject(AppUser collegeAccount, LocalDateTime now) {
        requirePendingForCollege(collegeAccount);
        status = BookingStatus.REJECTED;
        recordDecision(collegeAccount, now);
        slot.returnSeat();
    }

    /**
     * PENDING or APPROVED → CANCELLED by the system, not the student: the lab was removed (R15)
     * or the student was blocked (R19). The student sees the reason. The seat goes back.
     * Callers only pass bookings whose slot hasn't started.
     */
    public void cancelWithReason(String reason) {
        if (status.isFinal()) {
            throw new BookingRuleException("This booking is already " + status.name().toLowerCase() + ".");
        }
        status = BookingStatus.CANCELLED;
        cancelReason = Objects.requireNonNull(reason, "reason");
        slot.returnSeat();
    }

    /** PENDING or APPROVED → CANCELLED, only before the slot starts (D-12), and the seat goes back. */
    public void cancelByStudent(LocalDateTime now) {
        if (status.isFinal()) {
            throw new BookingRuleException("This booking is already " + status.name().toLowerCase() + ".");
        }
        if (slot.hasStartedAt(now)) {
            throw new BookingRuleException("This slot has already started, so the booking can't be cancelled.");
        }
        status = BookingStatus.CANCELLED;
        slot.returnSeat();
    }

    public boolean isOwnedBy(Long userId) {
        return student.getId() != null && student.getId().equals(userId);
    }

    private void requirePendingForCollege(AppUser collegeAccount) {
        if (collegeAccount == null || !collegeAccount.isCollege()) {
            throw new IllegalArgumentException("Only the lab's college can approve or reject bookings");
        }
        if (status != BookingStatus.PENDING) {
            throw new BookingRuleException("Only pending bookings can be approved or rejected. This one is "
                    + status.name().toLowerCase() + ".");
        }
    }

    private void recordDecision(AppUser admin, LocalDateTime now) {
        this.decidedBy = admin;
        this.decidedAt = now;
    }

    @Override
    public Long getId() {
        return id;
    }

    public AppUser getStudent() {
        return student;
    }

    public Slot getSlot() {
        return slot;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getDecidedAt() {
        return decidedAt;
    }

    public AppUser getDecidedBy() {
        return decidedBy;
    }

    public String getCancelReason() {
        return cancelReason;
    }
}
