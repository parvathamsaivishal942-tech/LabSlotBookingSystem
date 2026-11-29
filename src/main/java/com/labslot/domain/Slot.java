package com.labslot.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Objects;

import com.labslot.exception.BookingRuleException;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * One bookable time window in a lab.
 * Seats only change through {@link #takeSeat()} and {@link #returnSeat()}, which keep
 * 0 <= availableSeats <= totalSeats (rule R4).
 */
@Entity
@Table(name = "slots")
public class Slot extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lab_id", nullable = false)
    private Lab lab;

    @Column(name = "slot_date", nullable = false)
    private LocalDate date;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "total_seats", nullable = false)
    private int totalSeats;

    @Column(name = "available_seats", nullable = false)
    private int availableSeats;

    protected Slot() {
        // for JPA
    }

    /**
     * Last line of defence. Forms and services check these rules first and give friendlier messages (R7, R8).
     */
    public Slot(Lab lab, LocalDate date, LocalTime startTime, LocalTime endTime, int totalSeats) {
        Objects.requireNonNull(lab, "lab");
        if (!endTime.isAfter(startTime)) {
            throw new IllegalArgumentException("End time must be after start time");
        }
        if (totalSeats < 1 || totalSeats > lab.getCapacity()) {
            throw new IllegalArgumentException("Seats must be between 1 and the lab's capacity");
        }
        this.lab = lab;
        this.date = Objects.requireNonNull(date, "date");
        this.startTime = startTime;
        this.endTime = endTime;
        this.totalSeats = totalSeats;
        this.availableSeats = totalSeats;
    }

    /** Take one seat. Called only from {@link Booking#pending}. */
    void takeSeat() {
        if (availableSeats <= 0) {
            throw new BookingRuleException("Sorry, this slot is full.");
        }
        availableSeats--;
    }

    /** Give one seat back. Called only when a booking is rejected or cancelled (rule R5). */
    void returnSeat() {
        if (availableSeats >= totalSeats) {
            throw new IllegalStateException("Slot " + id + " already has all its seats free");
        }
        availableSeats++;
    }

    public LocalDateTime startsAt() {
        return LocalDateTime.of(date, startTime);
    }

    /** A slot counts as started from its start time onwards (rules R2 and D-12). */
    public boolean hasStartedAt(LocalDateTime now) {
        return !now.isBefore(startsAt());
    }

    public boolean isFull() {
        return availableSeats == 0;
    }

    public boolean isAtCollege(College college) {
        return lab.getCollege().equals(college);
    }

    @Override
    public Long getId() {
        return id;
    }

    public Lab getLab() {
        return lab;
    }

    public LocalDate getDate() {
        return date;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public int getTotalSeats() {
        return totalSeats;
    }

    public int getAvailableSeats() {
        return availableSeats;
    }
}
