package com.labslot.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.labslot.domain.AppUser;
import com.labslot.domain.Booking;
import com.labslot.domain.BookingStatus;
import com.labslot.domain.Slot;
import com.labslot.dto.view.BookingView;
import com.labslot.dto.view.StudentHomeView;
import com.labslot.exception.BookingRuleException;
import com.labslot.exception.NotFoundException;
import com.labslot.repository.AppUserRepository;
import com.labslot.repository.BookingRepository;
import com.labslot.repository.CollegeRepository;
import com.labslot.repository.LabRepository;
import com.labslot.repository.SlotRepository;

/**
 * The chef: every booking rule lives here or in the entities it calls.
 * Rules are numbered as in .planning/04-domain-model.md.
 *
 * <p><b>Locking order.</b> Each method that changes seats locks a row as its very first database read.
 * MySQL takes its "snapshot" for normal reads at the first normal read in a transaction, so reading
 * anything before the lock could hide a booking that another request committed while we waited.
 */
@Service
public class BookingService {

    private final BookingRepository bookings;
    private final SlotRepository slots;
    private final AppUserRepository users;
    private final CollegeRepository colleges;
    private final LabRepository labs;
    private final Clock clock;

    public BookingService(BookingRepository bookings, SlotRepository slots, AppUserRepository users,
            CollegeRepository colleges, LabRepository labs, Clock clock) {
        this.bookings = bookings;
        this.slots = slots;
        this.users = users;
        this.colleges = colleges;
        this.labs = labs;
        this.clock = clock;
    }

    /** A student requests a seat. Either the seat is taken and the booking saved, or nothing changes. */
    @Transactional
    public Booking book(Long studentId, Long slotId) {
        // Lock first (D-08). Two people can't take the last seat, and a double click waits here.
        Slot slot = slots.findByIdForUpdate(slotId)
                .orElseThrow(() -> new NotFoundException("We couldn't find that slot."));
        AppUser student = users.findById(studentId)
                .orElseThrow(() -> new NotFoundException("We couldn't find your account."));
        LocalDateTime now = LocalDateTime.now(clock);

        if (slot.isAtCollege(student.getHomeCollege())) {                                     // R1
            throw new BookingRuleException(CatalogService.OWN_COLLEGE_MESSAGE);
        }
        if (slot.hasStartedAt(now)) {                                                          // R2
            throw new BookingRuleException("This slot has already started. Choose a later one.");
        }
        if (bookings.existsByStudentIdAndSlotIdAndStatusIn(studentId, slotId, BookingStatus.ACTIVE)) { // R3
            throw new BookingRuleException("You've already requested this slot. Check My bookings.");
        }
        return bookings.save(Booking.pending(student, slot, now));                             // R4, D-17
    }

    /** A student cancels their own PENDING or APPROVED booking before the slot starts (D-12). */
    @Transactional
    public void cancel(Long studentId, Long bookingId) {
        // Lock the booking first, so a second click waits and then sees it's already cancelled.
        Booking booking = bookings.findByIdForUpdate(bookingId)
                .filter(b -> b.isOwnedBy(studentId))                                          // R6
                .orElseThrow(() -> new NotFoundException("We couldn't find that booking."));
        // Then lock its slot, because its seat count changes.
        slots.findByIdForUpdate(booking.getSlot().getId());

        booking.cancelByStudent(LocalDateTime.now(clock));                                    // R5
    }

    /** All of a student's bookings: upcoming ones soonest first, then past ones most recent first. */
    @Transactional(readOnly = true)
    public List<BookingView> bookingsFor(Long studentId) {
        LocalDateTime now = LocalDateTime.now(clock);
        return bookings.findByStudentIdOrderByCreatedAtDesc(studentId).stream()
                .map(b -> BookingView.of(b, now))
                .sorted(Comparator.comparing(BookingView::started)
                        .thenComparing((a, b) -> a.started()
                                ? b.startsAt().compareTo(a.startsAt())
                                : a.startsAt().compareTo(b.startsAt())))
                .toList();
    }

    @Transactional(readOnly = true)
    public StudentHomeView homeFor(Long studentId) {
        AppUser student = users.findById(studentId)
                .orElseThrow(() -> new NotFoundException("We couldn't find your account."));
        List<BookingView> upcoming = bookingsFor(studentId).stream().filter(b -> !b.started()).toList();

        long approved = upcoming.stream().filter(b -> b.status() == BookingStatus.APPROVED).count();
        long pending = upcoming.stream().filter(b -> b.status() == BookingStatus.PENDING).count();
        BookingView next = upcoming.stream().filter(b -> b.status() == BookingStatus.APPROVED).findFirst().orElse(null);

        Long homeId = student.getHomeCollege().getId();
        var otherColleges = colleges.findByIdNotOrderByNameAsc(homeId);
        long labsAvailable = otherColleges.stream().mapToLong(c -> labs.countByCollegeId(c.getId())).sum();

        return new StudentHomeView(student.getName(), student.getHomeCollege().getName(),
                approved, pending, labsAvailable, otherColleges.size(), next);
    }
}
