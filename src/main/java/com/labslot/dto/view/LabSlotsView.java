package com.labslot.dto.view;

import java.util.List;

/** The slots page: one lab and its upcoming slots. */
public record LabSlotsView(LabView lab, List<SlotView> slots) {
}
