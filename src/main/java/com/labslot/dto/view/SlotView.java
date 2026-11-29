package com.labslot.dto.view;

import java.time.LocalDate;
import java.time.LocalTime;

import com.labslot.domain.Slot;

/** One row on a lab's slot list. */
public record SlotView(Long id, LocalDate date, LocalTime startTime, LocalTime endTime,
        int availableSeats, int totalSeats, boolean requestedByMe) {

    public static SlotView of(Slot slot, boolean requestedByMe) {
        return new SlotView(slot.getId(), slot.getDate(), slot.getStartTime(), slot.getEndTime(),
                slot.getAvailableSeats(), slot.getTotalSeats(), requestedByMe);
    }

    public boolean isFull() {
        return availableSeats == 0;
    }

    /** 0-100, for the "seats left" bar. */
    public int getPercentFree() {
        return totalSeats == 0 ? 0 : Math.round(availableSeats * 100f / totalSeats);
    }

    /** Fewer than a fifth of the seats left: the bar turns red. */
    public boolean isAlmostFull() {
        return !isFull() && availableSeats * 5 < totalSeats;
    }
}
