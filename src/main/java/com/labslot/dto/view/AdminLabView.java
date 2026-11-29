package com.labslot.dto.view;

import java.util.List;

/** The admin's lab list: each college with its labs and how many upcoming slots each lab has. */
public record AdminLabView(Long collegeId, String collegeName, List<LabRow> labs) {

    public record LabRow(Long id, String name, int capacity, long upcomingSlots) {
    }
}
