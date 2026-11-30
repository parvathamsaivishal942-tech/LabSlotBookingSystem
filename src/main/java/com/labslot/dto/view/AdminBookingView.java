package com.labslot.dto.view;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import com.labslot.domain.AppUser;
import com.labslot.domain.Booking;
import com.labslot.domain.BookingStatus;
import com.labslot.domain.Slot;

/** One row on the admin's booking requests list. Student, home college, slot, lab and college must be loaded. */
public record AdminBookingView(Long id, BookingStatus status, Long studentId, String studentName, String studentEmail,
        String studentCollege, String labName, String collegeName, LocalDate date, LocalTime startTime,
        LocalTime endTime, int availableSeats, int totalSeats, LocalDateTime requestedAt, boolean started) {

    public static AdminBookingView of(Booking booking, LocalDateTime now) {
        AppUser student = booking.getStudent();
        Slot slot = booking.getSlot();
        return new AdminBookingView(booking.getId(), booking.getStatus(), student.getId(), student.getName(), student.getEmail(),
                student.getHomeCollege().getName(), slot.getLab().getName(), slot.getLab().getCollege().getName(),
                slot.getDate(), slot.getStartTime(), slot.getEndTime(), slot.getAvailableSeats(),
                slot.getTotalSeats(), booking.getCreatedAt(), slot.hasStartedAt(now));
    }

    /** Matches ReportService.file (R17): an approved booking whose session has started. */
    public boolean isReportable() {
        return status == BookingStatus.APPROVED && started;
    }

    /** Matches Booking.approve (R10): pending and not started. */
    public boolean isApprovable() {
        return status == BookingStatus.PENDING && !started;
    }

    /** Matches Booking.reject: any pending request. */
    public boolean isRejectable() {
        return status == BookingStatus.PENDING;
    }
}
