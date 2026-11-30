package com.labslot.domain;

import static com.labslot.domain.TestData.SLOT_DATE;
import static com.labslot.domain.TestData.START;
import static com.labslot.domain.TestData.admin;
import static com.labslot.domain.TestData.collegeAccount;
import static com.labslot.domain.TestData.slot;
import static com.labslot.domain.TestData.student;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.labslot.exception.BookingRuleException;

class BookingTest {

    private static final LocalDateTime BEFORE_SLOT = LocalDateTime.of(SLOT_DATE.minusDays(2), START);
    private static final LocalDateTime AFTER_START = LocalDateTime.of(SLOT_DATE, START).plusMinutes(1);

    private final AppUser priya = student("Priya");
    private final AppUser admin = admin();
    private final AppUser college = collegeAccount();

    @Test
    void bookingTakesOneSeatAndStartsPending() {
        Slot slot = slot(30);

        Booking booking = Booking.pending(priya, slot, BEFORE_SLOT);

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.PENDING);
        assertThat(slot.getAvailableSeats()).isEqualTo(29);
    }

    @Test
    void cannotBookAFullSlot() {
        Slot slot = slot(1);
        Booking.pending(student("Ravi"), slot, BEFORE_SLOT);

        assertThatThrownBy(() -> Booking.pending(priya, slot, BEFORE_SLOT))
                .isInstanceOf(BookingRuleException.class);
        assertThat(slot.getAvailableSeats()).isZero();
    }

    @Test
    void adminsCannotBook() {
        assertThatThrownBy(() -> Booking.pending(admin, slot(5), BEFORE_SLOT))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void approvingKeepsTheSeat() {
        Slot slot = slot(30);
        Booking booking = Booking.pending(priya, slot, BEFORE_SLOT);

        booking.approve(college, BEFORE_SLOT);

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.APPROVED);
        assertThat(booking.getDecidedBy()).isSameAs(college);
        assertThat(slot.getAvailableSeats()).isEqualTo(29);
    }

    @Test
    void rejectingGivesTheSeatBack() {
        Slot slot = slot(30);
        Booking booking = Booking.pending(priya, slot, BEFORE_SLOT);

        booking.reject(college, BEFORE_SLOT);

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.REJECTED);
        assertThat(slot.getAvailableSeats()).isEqualTo(30);
    }

    /** D-24: the lab's college decides. Students and the main admin can't. */
    @Test
    void onlyCollegeAccountsCanDecide() {
        Booking booking = Booking.pending(priya, slot(5), BEFORE_SLOT);

        assertThatThrownBy(() -> booking.approve(student("Ravi"), BEFORE_SLOT))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> booking.reject(admin, BEFORE_SLOT))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.PENDING);
    }

    /** The system cancels with a reason the student can see, and the seat goes back (R15, R19). */
    @Test
    void cancellingWithAReasonFreesTheSeatOnce() {
        Slot slot = slot(30);
        Booking booking = Booking.pending(priya, slot, BEFORE_SLOT);
        booking.approve(college, BEFORE_SLOT);

        booking.cancelWithReason("This lab was removed by the admin.");

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(booking.getCancelReason()).isEqualTo("This lab was removed by the admin.");
        assertThat(slot.getAvailableSeats()).isEqualTo(30);
        assertThatThrownBy(() -> booking.cancelWithReason("again")).isInstanceOf(BookingRuleException.class);
        assertThat(slot.getAvailableSeats()).isEqualTo(30);
    }

    @Test
    void onlyPendingBookingsCanBeDecided() {
        Booking booking = Booking.pending(priya, slot(5), BEFORE_SLOT);
        booking.approve(college, BEFORE_SLOT);

        assertThatThrownBy(() -> booking.reject(college, BEFORE_SLOT))
                .isInstanceOf(BookingRuleException.class);
    }

    @Test
    void cancellingPendingOrApprovedGivesTheSeatBack() {
        Slot slot = slot(30);
        Booking pending = Booking.pending(priya, slot, BEFORE_SLOT);
        Booking approved = Booking.pending(student("Ravi"), slot, BEFORE_SLOT);
        approved.approve(college, BEFORE_SLOT);

        pending.cancelByStudent(BEFORE_SLOT);
        approved.cancelByStudent(BEFORE_SLOT);

        assertThat(pending.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(approved.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(slot.getAvailableSeats()).isEqualTo(30);
    }

    /** Bug B1 from the original app: cancelling a rejected booking returned a second seat. */
    @Test
    void cancellingARejectedBookingIsRefusedAndSeatsStayCorrect() {
        Slot slot = slot(30);
        for (int i = 0; i < 9; i++) {
            Booking.pending(student("Student" + i), slot, BEFORE_SLOT);
        }
        Booking ravi = Booking.pending(student("Ravi"), slot, BEFORE_SLOT);
        assertThat(slot.getAvailableSeats()).isEqualTo(20);

        ravi.reject(college, BEFORE_SLOT);
        assertThat(slot.getAvailableSeats()).isEqualTo(21);

        assertThatThrownBy(() -> ravi.cancelByStudent(BEFORE_SLOT))
                .isInstanceOf(BookingRuleException.class);
        assertThat(slot.getAvailableSeats()).isEqualTo(21);
    }

    /** Bug B2 from the original app: a double-clicked cancel returned two seats. */
    @Test
    void cancellingTwiceReturnsOnlyOneSeat() {
        Slot slot = slot(30);
        Booking booking = Booking.pending(priya, slot, BEFORE_SLOT);

        booking.cancelByStudent(BEFORE_SLOT);

        assertThatThrownBy(() -> booking.cancelByStudent(BEFORE_SLOT))
                .isInstanceOf(BookingRuleException.class);
        assertThat(slot.getAvailableSeats()).isEqualTo(30);
    }

    /** Rule R10: an admin can't approve a request once its slot has started, but can still reject it. */
    @Test
    void cannotApproveAfterTheSlotStartsButCanReject() {
        Slot slot = slot(30);
        Booking booking = Booking.pending(priya, slot, BEFORE_SLOT);

        assertThatThrownBy(() -> booking.approve(college, AFTER_START))
                .isInstanceOf(BookingRuleException.class)
                .hasMessageContaining("already started");
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.PENDING);

        booking.reject(college, AFTER_START);
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.REJECTED);
        assertThat(slot.getAvailableSeats()).isEqualTo(30);
    }

    /** Decision D-12: no cancelling once the slot has started. */
    @Test
    void cannotCancelAfterTheSlotStarts() {
        Slot slot = slot(30);
        Booking booking = Booking.pending(priya, slot, BEFORE_SLOT);
        booking.approve(college, BEFORE_SLOT);

        assertThatThrownBy(() -> booking.cancelByStudent(AFTER_START))
                .isInstanceOf(BookingRuleException.class)
                .hasMessageContaining("already started");
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.APPROVED);
        assertThat(slot.getAvailableSeats()).isEqualTo(29);
    }
}
