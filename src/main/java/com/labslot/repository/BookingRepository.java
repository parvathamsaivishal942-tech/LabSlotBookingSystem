package com.labslot.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.labslot.domain.Booking;
import com.labslot.domain.BookingStatus;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    /** Rule R3: does this student already hold an active (PENDING or APPROVED) booking for this slot? */
    boolean existsByStudentIdAndSlotIdAndStatusIn(Long studentId, Long slotId, Collection<BookingStatus> statuses);

    /** "My bookings", newest first, with slot, lab and college loaded for the page. */
    @EntityGraph(attributePaths = {"slot", "slot.lab", "slot.lab.college"})
    List<Booking> findByStudentIdOrderByCreatedAtDesc(Long studentId);

    /** Rule R6: a student can only load their own booking. */
    Optional<Booking> findByIdAndStudentId(Long id, Long studentId);

    /** Admin requests list, filtered by status, oldest first so nothing waits forever. */
    @EntityGraph(attributePaths = {"student", "student.homeCollege", "slot", "slot.lab", "slot.lab.college"})
    List<Booking> findByStatusOrderByCreatedAtAsc(BookingStatus status);

    /** Admin requests list, every status, newest first. */
    @EntityGraph(attributePaths = {"student", "student.homeCollege", "slot", "slot.lab", "slot.lab.college"})
    List<Booking> findAllByOrderByCreatedAtDesc();

    long countByStudentIdAndStatus(Long studentId, BookingStatus status);
}
