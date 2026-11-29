package com.labslot.domain;

import static com.labslot.domain.TestData.SLOT_DATE;
import static com.labslot.domain.TestData.START;
import static com.labslot.domain.TestData.admin;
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

        booking.approve(admin, BEFORE_SLOT);

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.APPROVED);
        assertThat(booking.getDecidedBy()).isSameAs(admin);
        assertThat(slot.getAvailableSeats()).isEqualTo(29);
    }

    @Test
    void rejectingGivesTheSeatBack() {
        Slot slot = slot(30);
        Booking booking = Booking.pending(priya, slot, BEFORE_SLOT);

        booking.reject(admin, BEFORE_SLOT);

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.REJECTED);
        assertThat(slot.getAvailableSeats()).isEqualTo(30);
    }

    @Test
    void onlyAdminsCanDecide() {
        Booking booking = Booking.pending(priya, slot(5), BEFORE_SLOT);

        assertThatThrownBy(() -> booking.approve(student("Ravi"), BEFORE_SLOT))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void onlyPendingBookingsCanBeDecided() {
        Booking booking = Booking.pending(priya, slot(5), BEFORE_SLOT);
        booking.approve(admin, BEFORE_SLOT);

        assertThatThrownBy(() -> booking.reject(admin, BEFORE_SLOT))
                .isInstanceOf(BookingRuleException.class);
    }

    @Test
    void cancellingPendingOrApprovedGivesTheSeatBack() {
        Slot slot = slot(30);
        Booking pending = Booking.pending(priya, slot, BEFORE_SLOT);
        Booking approved = Booking.pending(student("Ravi"), slot, BEFORE_SLOT);
        approved.approve(admin, BEFORE_SLOT);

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

        ravi.reject(admin, BEFORE_SLOT);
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

        assertThatThrownBy(() -> booking.approve(admin, AFTER_START))
                .isInstanceOf(BookingRuleException.class)
                .hasMessageContaining("already started");
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.PENDING);

        booking.reject(admin, AFTER_START);
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.REJECTED);
        assertThat(slot.getAvailableSeats()).isEqualTo(30);
    }

    /** Decision D-12: no cancelling once the slot has started. */
    @Test
    void cannotCancelAfterTheSlotStarts() {
        Slot slot = slot(30);
        Booking booking = Booking.pending(priya, slot, BEFORE_SLOT);
        booking.approve(admin, BEFORE_SLOT);

        assertThatThrownBy(() -> booking.cancelByStudent(AFTER_START))
                .isInstanceOf(BookingRuleException.class)
                .hasMessageContaining("already started");
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.APPROVED);
        assertThat(slot.getAvailableSeats()).isEqualTo(29);
    }
}
