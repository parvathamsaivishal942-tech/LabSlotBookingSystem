package com.labslot.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.labslot.FixedClockConfig;
import com.labslot.domain.AppUser;
import com.labslot.domain.Booking;
import com.labslot.domain.BookingStatus;
import com.labslot.domain.College;
import com.labslot.domain.Lab;
import com.labslot.domain.Slot;
import com.labslot.dto.view.BookingView;
import com.labslot.dto.view.SlotView;
import com.labslot.dto.view.StudentHomeView;
import com.labslot.exception.BookingRuleException;
import com.labslot.exception.NotFoundException;
import com.labslot.repository.AppUserRepository;
import com.labslot.repository.BookingRepository;
import com.labslot.repository.CollegeRepository;
import com.labslot.repository.LabRepository;
import com.labslot.repository.SlotRepository;

/**
 * Every booking rule from .planning/04-domain-model.md, run through the real services and an H2 database.
 * "Now" is fixed at 1 Jan 2030, 09:00 (FixedClockConfig).
 */
@SpringBootTest
@ActiveProfiles("test")
@Import(FixedClockConfig.class)
@Transactional
class BookingServiceTest {

    private static final LocalDate LATER = LocalDate.of(2030, 1, 10);

    @Autowired private BookingService bookingService;
    @Autowired private CatalogService catalog;
    @Autowired private CollegeRepository colleges;
    @Autowired private LabRepository labs;
    @Autowired private SlotRepository slots;
    @Autowired private AppUserRepository users;
    @Autowired private BookingRepository bookings;

    private College cmr;
    private College eit;
    private Lab eitPhysics;
    private Slot futureSlot;
    private AppUser priya;
    private AppUser ravi;

    @BeforeEach
    void setUp() {
        List<College> all = colleges.findAllByOrderByNameAsc();
        cmr = all.get(0);
        eit = all.get(1);
        eitPhysics = labs.save(new Lab(eit, "Physics Lab", 30));
        futureSlot = slots.save(new Slot(eitPhysics, LATER, LocalTime.of(10, 0), LocalTime.of(12, 0), 5));
        priya = users.save(AppUser.student("Priya", "priya@cmr.edu", "{bcrypt}x", cmr));
        ravi = users.save(AppUser.student("Ravi", "ravi@cmr.edu", "{bcrypt}x", cmr));
    }

    private int seatsLeft(Slot slot) {
        return slots.findById(slot.getId()).orElseThrow().getAvailableSeats();
    }

    @Test
    void bookingTakesASeatAndStartsPending() {
        Booking booking = bookingService.book(priya.getId(), futureSlot.getId());

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.PENDING);
        assertThat(seatsLeft(futureSlot)).isEqualTo(4);
    }

    @Test
    void r1_cannotBookAtOwnCollege() {
        Lab cmrLab = labs.save(new Lab(cmr, "Computer Lab", 40));
        Slot ownSlot = slots.save(new Slot(cmrLab, LATER, LocalTime.of(10, 0), LocalTime.of(12, 0), 10));

        assertThatThrownBy(() -> bookingService.book(priya.getId(), ownSlot.getId()))
                .isInstanceOf(BookingRuleException.class)
                .hasMessageContaining("own college");
        assertThat(seatsLeft(ownSlot)).isEqualTo(10);
    }

    @Test
    void r2_cannotBookASlotThatHasStarted() {
        Slot startedSlot = slots.save(new Slot(eitPhysics, LocalDate.of(2030, 1, 1),
                LocalTime.of(8, 0), LocalTime.of(10, 0), 5));

        assertThatThrownBy(() -> bookingService.book(priya.getId(), startedSlot.getId()))
                .isInstanceOf(BookingRuleException.class)
                .hasMessageContaining("already started");
    }

    @Test
    void r3_cannotHoldTwoActiveBookingsForOneSlot() {
        bookingService.book(priya.getId(), futureSlot.getId());

        assertThatThrownBy(() -> bookingService.book(priya.getId(), futureSlot.getId()))
                .isInstanceOf(BookingRuleException.class)
                .hasMessageContaining("already requested");
        assertThat(seatsLeft(futureSlot)).isEqualTo(4);
    }

    @Test
    void r4_cannotBookAFullSlot() {
        Slot oneSeat = slots.save(new Slot(eitPhysics, LATER, LocalTime.of(14, 0), LocalTime.of(16, 0), 1));
        bookingService.book(ravi.getId(), oneSeat.getId());

        assertThatThrownBy(() -> bookingService.book(priya.getId(), oneSeat.getId()))
                .isInstanceOf(BookingRuleException.class)
                .hasMessageContaining("full");
        assertThat(seatsLeft(oneSeat)).isZero();
    }

    @Test
    void r9_canBookAgainAfterCancelling() {
        Booking first = bookingService.book(priya.getId(), futureSlot.getId());
        bookingService.cancel(priya.getId(), first.getId());

        Booking second = bookingService.book(priya.getId(), futureSlot.getId());

        assertThat(second.getId()).isNotEqualTo(first.getId());
        assertThat(seatsLeft(futureSlot)).isEqualTo(4);
    }

    @Test
    void unknownSlotIsNotFound() {
        assertThatThrownBy(() -> bookingService.book(priya.getId(), 999_999L))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void cancellingGivesTheSeatBack() {
        Booking booking = bookingService.book(priya.getId(), futureSlot.getId());

        bookingService.cancel(priya.getId(), booking.getId());

        assertThat(bookings.findById(booking.getId()).orElseThrow().getStatus()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(seatsLeft(futureSlot)).isEqualTo(5);
    }

    /** Bug B2: a second cancel is refused, so the seat comes back only once. */
    @Test
    void cancellingTwiceReturnsOneSeat() {
        Booking booking = bookingService.book(priya.getId(), futureSlot.getId());
        bookingService.cancel(priya.getId(), booking.getId());

        assertThatThrownBy(() -> bookingService.cancel(priya.getId(), booking.getId()))
                .isInstanceOf(BookingRuleException.class);
        assertThat(seatsLeft(futureSlot)).isEqualTo(5);
    }

    /** R6: Ravi can't cancel Priya's booking. It looks as if it doesn't exist, so nothing leaks. */
    @Test
    void r6_cannotCancelSomeoneElsesBooking() {
        Booking booking = bookingService.book(priya.getId(), futureSlot.getId());

        assertThatThrownBy(() -> bookingService.cancel(ravi.getId(), booking.getId()))
                .isInstanceOf(NotFoundException.class);
        assertThat(bookings.findById(booking.getId()).orElseThrow().getStatus()).isEqualTo(BookingStatus.PENDING);
        assertThat(seatsLeft(futureSlot)).isEqualTo(4);
    }

    @Test
    void catalogHidesOwnCollegeEverywhere() {
        assertThat(catalog.collegesFor(priya.getId())).extracting(c -> c.name())
                .containsExactly("Example Institute of Technology");
        assertThatThrownBy(() -> catalog.labsAt(cmr.getId(), priya.getId()))
                .isInstanceOf(BookingRuleException.class);
    }

    @Test
    void slotListHidesStartedSlotsAndMarksRequestedOnes() {
        slots.save(new Slot(eitPhysics, LocalDate.of(2030, 1, 1), LocalTime.of(8, 0), LocalTime.of(10, 0), 5));
        Slot laterToday = slots.save(new Slot(eitPhysics, LocalDate.of(2030, 1, 1),
                LocalTime.of(14, 0), LocalTime.of(16, 0), 5));
        bookingService.book(priya.getId(), futureSlot.getId());

        List<SlotView> shown = catalog.slotsFor(eitPhysics.getId(), priya.getId()).slots();

        assertThat(shown).extracting(SlotView::id).containsExactly(laterToday.getId(), futureSlot.getId());
        assertThat(shown.get(0).requestedByMe()).isFalse();
        assertThat(shown.get(1).requestedByMe()).isTrue();
    }

    @Test
    void homeCountsApprovedAndPendingAndShowsNextSession() {
        AppUser eitAccount = users.save(AppUser.collegeAccount("Lab Coordinator", "labs@eit.local", "{bcrypt}x", eit));
        Slot sooner = slots.save(new Slot(eitPhysics, LocalDate.of(2030, 1, 5), LocalTime.of(10, 0), LocalTime.of(12, 0), 5));
        Booking approved = bookingService.book(priya.getId(), sooner.getId());
        approved.approve(eitAccount, FixedClockConfig.NOW);
        bookingService.book(priya.getId(), futureSlot.getId());

        StudentHomeView home = bookingService.homeFor(priya.getId());

        assertThat(home.upcomingApproved()).isEqualTo(1);
        assertThat(home.pending()).isEqualTo(1);
        assertThat(home.labsAvailable()).isEqualTo(1);
        assertThat(home.nextSession()).isNotNull();
        assertThat(home.nextSession().date()).isEqualTo(LocalDate.of(2030, 1, 5));
    }

    @Test
    void bookingListPutsSoonestUpcomingFirst() {
        Slot sooner = slots.save(new Slot(eitPhysics, LocalDate.of(2030, 1, 5), LocalTime.of(10, 0), LocalTime.of(12, 0), 5));
        bookingService.book(priya.getId(), futureSlot.getId());
        bookingService.book(priya.getId(), sooner.getId());

        assertThat(bookingService.bookingsFor(priya.getId()))
                .extracting(BookingView::date)
                .containsExactly(LocalDate.of(2030, 1, 5), LATER);
    }
}
