package com.labslot.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.labslot.domain.Booking;
import com.labslot.domain.BookingStatus;

import jakarta.persistence.LockModeType;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    /** Rule R3: does this student already hold an active (PENDING or APPROVED) booking for this slot? */
    boolean existsByStudentIdAndSlotIdAndStatusIn(Long studentId, Long slotId, Collection<BookingStatus> statuses);

    /** "My bookings", newest first, with slot, lab and college loaded for the page. */
    @EntityGraph(attributePaths = {"slot", "slot.lab", "slot.lab.college"})
    List<Booking> findByStudentIdOrderByCreatedAtDesc(Long studentId);

    /** Rule R6: a student can only load their own booking. */
    Optional<Booking> findByIdAndStudentId(Long id, Long studentId);

    /**
     * Loads a booking and locks its row until the transaction ends (D-08).
     * Used before any status change, so a double-clicked Cancel waits for the first click to finish
     * and then sees the booking is already cancelled.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.id = :id")
    Optional<Booking> findByIdForUpdate(@Param("id") Long id);

    /** Which slots of this lab the student has already requested (to show "You requested this"). */
    @Query("""
            select b.slot.id from Booking b
            where b.student.id = :studentId and b.slot.lab.id = :labId and b.status in :statuses
            """)
    Set<Long> findSlotIdsWithStatus(@Param("studentId") Long studentId, @Param("labId") Long labId,
            @Param("statuses") Collection<BookingStatus> statuses);

    /**
     * The booking's slot id, read without locking, so callers can lock the slot before the booking
     * (lock order D-32: student → slots → bookings).
     */
    @Query("select b.slot.id from Booking b where b.id = :id")
    Optional<Long> findSlotIdById(@Param("id") Long id);

    /** Same, but only if the booking is this student's (R6). */
    @Query("select b.slot.id from Booking b where b.id = :id and b.student.id = :studentId")
    Optional<Long> findSlotIdByIdAndStudentId(@Param("id") Long id, @Param("studentId") Long studentId);

    /** A lab's bookings with these statuses, locked, lowest id first (lock order D-32). Used when removing a lab. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.slot.lab.id = :labId and b.status in :statuses order by b.id")
    List<Booking> findByLabIdAndStatusInForUpdate(@Param("labId") Long labId,
            @Param("statuses") Collection<BookingStatus> statuses);

    /** The slots of a student's bookings with these statuses, to lock them before the bookings (D-32). */
    @Query("select distinct b.slot.id from Booking b where b.student.id = :studentId and b.status in :statuses")
    List<Long> findSlotIdsByStudentIdAndStatusIn(@Param("studentId") Long studentId,
            @Param("statuses") Collection<BookingStatus> statuses);

    /** A student's bookings with these statuses, locked, lowest id first (D-32). Used when blocking. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.student.id = :studentId and b.status in :statuses order by b.id")
    List<Booking> findByStudentIdAndStatusInForUpdate(@Param("studentId") Long studentId,
            @Param("statuses") Collection<BookingStatus> statuses);

    /** R16: has this lab ever had a booking, in any status? */
    long countBySlotLabId(Long labId);

    /** Bookings for a lab's slots with these statuses, for the admin's lab list. */
    long countBySlotLabIdAndStatusIn(Long labId, Collection<BookingStatus> statuses);

    /** A college's requests list (R14), filtered by status, oldest first. */
    @EntityGraph(attributePaths = {"student", "student.homeCollege", "slot", "slot.lab", "slot.lab.college"})
    List<Booking> findBySlotLabCollegeIdAndStatusOrderByCreatedAtAsc(Long collegeId, BookingStatus status);

    /** A college's requests list, every status, newest first. */
    @EntityGraph(attributePaths = {"student", "student.homeCollege", "slot", "slot.lab", "slot.lab.college"})
    List<Booking> findBySlotLabCollegeIdOrderByCreatedAtDesc(Long collegeId);

    /** Admin requests list, filtered by status, oldest first so nothing waits forever. */
    @EntityGraph(attributePaths = {"student", "student.homeCollege", "slot", "slot.lab", "slot.lab.college"})
    List<Booking> findByStatusOrderByCreatedAtAsc(BookingStatus status);

    /** Admin requests list, every status, newest first. */
    @EntityGraph(attributePaths = {"student", "student.homeCollege", "slot", "slot.lab", "slot.lab.college"})
    List<Booking> findAllByOrderByCreatedAtDesc();

    long countByStudentIdAndStatus(Long studentId, BookingStatus status);

    long countByStatus(BookingStatus status);

    /** Requests for one college's labs with this status, for the college dashboard. */
    long countBySlotLabCollegeIdAndStatus(Long collegeId, BookingStatus status);
}
