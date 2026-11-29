package com.labslot.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import org.springframework.format.annotation.DateTimeFormat;

import com.labslot.dto.validation.EndAfterStart;
import com.labslot.dto.validation.HasTimeRange;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * The admin's "Add a slot" form. Checked here: required fields, end after start (R8).
 * Checked in AdminCatalogService: not in the past, seats ≤ lab capacity (R7), no overlap (R11).
 */
@EndAfterStart
public class SlotForm implements HasTimeRange {

    @NotNull(message = "Choose a lab.")
    private Long labId;

    @NotNull(message = "Choose a date.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate date;

    @NotNull(message = "Choose a start time.")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime startTime;

    @NotNull(message = "Choose an end time.")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime endTime;

    @NotNull(message = "Enter how many seats.")
    @Min(value = 1, message = "A slot needs at least 1 seat.")
    @Max(value = 1000, message = "Use 1000 seats or fewer.")
    private Integer seats;

    public Long getLabId() {
        return labId;
    }

    public void setLabId(Long labId) {
        this.labId = labId;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    @Override
    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    @Override
    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    public Integer getSeats() {
        return seats;
    }

    public void setSeats(Integer seats) {
        this.seats = seats;
    }
}
