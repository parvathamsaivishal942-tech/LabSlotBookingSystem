package com.labslot.dto.view;

import java.util.List;

/** The labs page: one college and its labs. */
public record CollegeLabsView(CollegeView college, List<LabView> labs) {
}
