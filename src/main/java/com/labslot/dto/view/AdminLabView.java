package com.labslot.dto.view;

import java.time.LocalDateTime;
import java.util.List;

/** A lab list: each college with its labs, for the main admin (all labs) and for a college (its own). */
public record AdminLabView(Long collegeId, String collegeName, List<LabRow> labs) {

    /**
     * @param activeBookings PENDING or APPROVED bookings, which removing the lab would cancel if not yet started
     * @param archivedAt     null while the lab is active
     */
    public record LabRow(Long id, String name, int capacity, long upcomingSlots, long activeBookings,
            boolean archived, LocalDateTime archivedAt) {
    }
}
