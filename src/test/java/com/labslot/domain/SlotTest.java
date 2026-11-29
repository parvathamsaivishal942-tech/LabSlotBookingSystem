package com.labslot.domain;

import static com.labslot.domain.TestData.END;
import static com.labslot.domain.TestData.SLOT_DATE;
import static com.labslot.domain.TestData.START;
import static com.labslot.domain.TestData.lab;
import static com.labslot.domain.TestData.slot;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import java.time.LocalTime;

import org.junit.jupiter.api.Test;

import com.labslot.exception.BookingRuleException;

class SlotTest {

    @Test
    void newSlotStartsWithEverySeatFree() {
        Slot slot = slot(30);

        assertThat(slot.getTotalSeats()).isEqualTo(30);
        assertThat(slot.getAvailableSeats()).isEqualTo(30);
        assertThat(slot.isFull()).isFalse();
    }

    @Test
    void endTimeMustBeAfterStartTime() {
        assertThatThrownBy(() -> new Slot(lab(30), SLOT_DATE, START, START, 10))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Slot(lab(30), SLOT_DATE, START, LocalTime.of(9, 0), 10))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void seatsMustFitTheLab() {
        assertThatThrownBy(() -> new Slot(lab(30), SLOT_DATE, START, END, 31))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Slot(lab(30), SLOT_DATE, START, END, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void takeSeatRefusesWhenFull() {
        Slot slot = slot(1);
        slot.takeSeat();

        assertThat(slot.isFull()).isTrue();
        assertThatThrownBy(slot::takeSeat)
                .isInstanceOf(BookingRuleException.class)
                .hasMessageContaining("full");
        assertThat(slot.getAvailableSeats()).isZero();
    }

    @Test
    void returnSeatNeverGoesAboveTotal() {
        Slot slot = slot(2);

        assertThatThrownBy(slot::returnSeat).isInstanceOf(IllegalStateException.class);
        assertThat(slot.getAvailableSeats()).isEqualTo(2);
    }

    @Test
    void slotHasStartedFromItsStartTime() {
        Slot slot = slot(5);
        LocalDateTime start = LocalDateTime.of(SLOT_DATE, START);

        assertThat(slot.hasStartedAt(start.minusMinutes(1))).isFalse();
        assertThat(slot.hasStartedAt(start)).isTrue();
        assertThat(slot.hasStartedAt(start.plusHours(5))).isTrue();
    }
}
