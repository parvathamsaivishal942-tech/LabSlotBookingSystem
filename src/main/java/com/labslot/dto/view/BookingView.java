package com.labslot.dto.view;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import com.labslot.domain.Booking;
import com.labslot.domain.BookingStatus;
import com.labslot.domain.Slot;

/**
 * One row on "My bookings". The booking's slot, lab and college must already be loaded.
 * canCancel and canBookAgain are worked out here so the page never decides rules itself.
 */
public record BookingView(Long id, BookingStatus status, Long labId, String labName, String collegeName,
        LocalDate date, LocalTime startTime, LocalTime endTime, boolean started, String cancelReason, boolean labActive) {

    public static BookingView of(Booking booking, LocalDateTime now) {
        Slot slot = booking.getSlot();
        return new BookingView(booking.getId(), booking.getStatus(), slot.getLab().getId(), slot.getLab().getName(),
                slot.getLab().getCollege().getName(), slot.getDate(), slot.getStartTime(), slot.getEndTime(),
                slot.hasStartedAt(now), booking.getCancelReason(), slot.getLab().isActive());
    }

    /** Matches Booking.cancelByStudent: active and the slot hasn't started (D-12). */
    public boolean isCancellable() {
        return status.isActive() && !started;
    }

    /**
     * A rejected or cancelled booking for a slot that hasn't started can be requested again (R9), unless
     * the system cancelled it (lab removed, student blocked) or the lab is gone.
     */
    public boolean isRebookable() {
        return status.isFinal() && !started && labActive && cancelReason == null;
    }

    public LocalDateTime startsAt() {
        return LocalDateTime.of(date, startTime);
    }
}
