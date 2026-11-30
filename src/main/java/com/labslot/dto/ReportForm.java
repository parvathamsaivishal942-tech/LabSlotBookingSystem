package com.labslot.dto;

import com.labslot.domain.ReportCategory;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** A college's report about a student (D-28). Which bookings can be reported is checked in ReportService (R17). */
public class ReportForm {

    @NotNull(message = "Choose the booking you're reporting.")
    private Long bookingId;

    @NotNull(message = "Choose what happened.")
    private ReportCategory category;

    @NotBlank(message = "Describe what happened, so the main admin can decide fairly.")
    @Size(max = 1000, message = "Use 1000 characters or fewer.")
    private String description;

    public Long getBookingId() {
        return bookingId;
    }

    public void setBookingId(Long bookingId) {
        this.bookingId = bookingId;
    }

    public ReportCategory getCategory() {
        return category;
    }

    public void setCategory(ReportCategory category) {
        this.category = category;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
