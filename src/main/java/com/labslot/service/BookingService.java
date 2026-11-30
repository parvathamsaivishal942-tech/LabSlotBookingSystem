package com.labslot.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.labslot.domain.LabStatus;
import com.labslot.domain.AppUser;
import com.labslot.domain.Booking;
import com.labslot.domain.BookingStatus;
import com.labslot.domain.College;
import com.labslot.domain.CollegeStatus;
import com.labslot.domain.Slot;
import com.labslot.dto.view.AdminBookingView;
import com.labslot.dto.view.BookingView;
import com.labslot.dto.view.StudentHomeView;
import com.labslot.exception.BookingRuleException;
import com.labslot.exception.NotFoundException;
import com.labslot.repository.AppUserRepository;
import com.labslot.repository.BookingRepository;
import com.labslot.repository.CollegeRepository;
import com.labslot.repository.LabRepository;
import com.labslot.repository.SlotRepository;
import com.labslot.repository.StudentBlockRepository;

/**
 * The chef: every booking rule lives here or in the entities it calls.
 * Rules are numbered as in .planning/04-domain-model.md.
 *
 * <p><b>Locking.</b> Every change to seats locks rows in one fixed order (D-32):
 * the student's user row, then slot rows (lowest id first), then booking rows. Using one order everywhere
 * means two actions can never wait on each other forever. Data is checked only after the locks are taken,
 * so a request that waited sees what the request before it committed (D-22). Ids needed to find the right
 * rows may be read first: those reads only find ids and decide nothing.
 */
@Service
public class BookingService {

    private final BookingRepository bookings;
    private final SlotRepository slots;
    private final AppUserRepository users;
    private final CollegeRepository colleges;
    private final LabRepository labs;
    private final StudentBlockRepository blocks;
    private final Clock clock;

    public BookingService(BookingRepository bookings, SlotRepository slots, AppUserRepository users,
            CollegeRepository colleges, LabRepository labs, StudentBlockRepository blocks, Clock clock) {
        this.blocks = blocks;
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
        // Lock order D-32: the student, then the slot. A double click waits here; so does a booking made
        // while the admin is blocking this student. Two people can't take the last seat (D-08).
        AppUser student = users.findByIdForUpdate(studentId)
                .orElseThrow(() -> new NotFoundException("We couldn't find your account."));
        Slot slot = slots.findByIdForUpdate(slotId)
                .orElseThrow(() -> new NotFoundException("We couldn't find that slot."));
        LocalDateTime now = LocalDateTime.now(clock);

        blocks.findActive(studentId, now).stream().findFirst().ifPresent(block -> {           // R19
            throw new BookingRuleException(StudentBlockService.blockedMessage(block));
        });
        if (slot.isAtCollege(student.getHomeCollege())) {                                     // R1
            throw new BookingRuleException(CatalogService.OWN_COLLEGE_MESSAGE);
        }
        if (!slot.getLab().getCollege().isActive()) {                                          // R12
            throw new BookingRuleException("This college isn't taking bookings right now.");
        }
        if (!slot.getLab().isActive()) {                                                       // R15
            throw new BookingRuleException("This lab was removed, so it can't be booked.");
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
        Long slotId = bookings.findSlotIdByIdAndStudentId(bookingId, studentId)              // R6
                .orElseThrow(() -> new NotFoundException("We couldn't find that booking."));
        // Lock order D-32: slot, then booking. A second click waits here, then sees it's already cancelled.
        slots.findByIdForUpdate(slotId);
        Booking booking = bookings.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new NotFoundException("We couldn't find that booking."));

        booking.cancelByStudent(LocalDateTime.now(clock));                                    // R5
    }

    /** The lab's college approves a PENDING request before its slot starts (R10, R14). */
    @Transactional
    public void approve(Long collegeAccountId, Long bookingId) {
        Booking booking = lockForDecision(bookingId);
        booking.approve(collegeThatOwns(booking, collegeAccountId), LocalDateTime.now(clock));
    }

    /** The lab's college rejects a PENDING request. The seat goes back exactly once (R5, R14). */
    @Transactional
    public void reject(Long collegeAccountId, Long bookingId) {
        Booking booking = lockForDecision(bookingId);
        booking.reject(collegeThatOwns(booking, collegeAccountId), LocalDateTime.now(clock));
    }

    /** Lock order D-32: the slot first, then the booking. */
    private Booking lockForDecision(Long bookingId) {
        Long slotId = bookings.findSlotIdById(bookingId)
                .orElseThrow(() -> new NotFoundException("We couldn't find that booking request."));
        slots.findByIdForUpdate(slotId);
        return bookings.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new NotFoundException("We couldn't find that booking request."));
    }

    /**
     * R13, R14: only an active college account whose college owns the booking's lab may decide.
     * Another college's request looks as if it doesn't exist, so nothing leaks.
     */
    private AppUser collegeThatOwns(Booking booking, Long collegeAccountId) {
        AppUser account = users.findById(collegeAccountId)
                .filter(AppUser::isCollege)
                .orElseThrow(() -> new NotFoundException("We couldn't find that booking request."));
        College college = CollegeService.activeCollegeOf(account);
        if (!booking.getSlot().getLab().getCollege().getId().equals(college.getId())) {
            throw new NotFoundException("We couldn't find that booking request.");
        }
        return account;
    }

    /** A college's requests list: only bookings for its own labs (R13). A null status means every status. */
    @Transactional(readOnly = true)
    public List<AdminBookingView> requestsForCollege(Long collegeId, BookingStatus status) {
        LocalDateTime now = LocalDateTime.now(clock);
        List<Booking> rows = status == null
                ? bookings.findBySlotLabCollegeIdOrderByCreatedAtDesc(collegeId)
                : bookings.findBySlotLabCollegeIdAndStatusOrderByCreatedAtAsc(collegeId, status);
        return rows.stream().map(b -> AdminBookingView.of(b, now)).toList();
    }

    @Transactional(readOnly = true)
    public Map<BookingStatus, Long> requestCountsForCollege(Long collegeId) {
        Map<BookingStatus, Long> counts = new EnumMap<>(BookingStatus.class);
        for (BookingStatus s : BookingStatus.values()) {
            counts.put(s, bookings.countBySlotLabCollegeIdAndStatus(collegeId, s));
        }
        return counts;
    }

    /** The admin's requests list. A null status means every status, newest first. */
    @Transactional(readOnly = true)
    public List<AdminBookingView> requests(BookingStatus status) {
        LocalDateTime now = LocalDateTime.now(clock);
        List<Booking> rows = status == null
                ? bookings.findAllByOrderByCreatedAtDesc()
                : bookings.findByStatusOrderByCreatedAtAsc(status);
        return rows.stream().map(b -> AdminBookingView.of(b, now)).toList();
    }

    /** How many requests have each status, for the filter tabs. */
    @Transactional(readOnly = true)
    public Map<BookingStatus, Long> requestCounts() {
        Map<BookingStatus, Long> counts = new EnumMap<>(BookingStatus.class);
        for (BookingStatus s : BookingStatus.values()) {
            counts.put(s, bookings.countByStatus(s));
        }
        return counts;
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
        var otherColleges = colleges.findByStatusAndIdNotOrderByNameAsc(CollegeStatus.ACTIVE, homeId);
        long labsAvailable = otherColleges.stream().mapToLong(c -> labs.countByCollegeIdAndStatus(c.getId(), LabStatus.ACTIVE)).sum();

        return new StudentHomeView(student.getName(), student.getHomeCollege().getName(),
                approved, pending, labsAvailable, otherColleges.size(), next);
    }
}
