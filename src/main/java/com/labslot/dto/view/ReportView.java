package com.labslot.dto.view;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import com.labslot.domain.ReportCategory;
import com.labslot.domain.ReportStatus;
import com.labslot.domain.StudentReport;

/**
 * A college's report, for the college and the main admin. Never shown to the student (R21).
 * The report's student, college, booking, slot and lab must be loaded.
 */
public record ReportView(Long id, ReportStatus status, ReportCategory category, String description,
        LocalDateTime createdAt, Long studentId, String studentName, String studentEmail, String studentCollege,
        String reportingCollege, Long bookingId, String labName, LocalDate slotDate, LocalTime startTime,
        LocalTime endTime, String adminNote, LocalDateTime reviewedAt) {

    public static ReportView of(StudentReport r) {
        var slot = r.getBooking().getSlot();
        return new ReportView(r.getId(), r.getStatus(), r.getCategory(), r.getDescription(), r.getCreatedAt(),
                r.getStudent().getId(), r.getStudent().getName(), r.getStudent().getEmail(),
                r.getStudent().getHomeCollege().getName(), r.getCollege().getName(), r.getBooking().getId(),
                slot.getLab().getName(), slot.getDate(), slot.getStartTime(), slot.getEndTime(),
                r.getAdminNote(), r.getReviewedAt());
    }

    public boolean isOpen() {
        return status == ReportStatus.OPEN;
    }
}
