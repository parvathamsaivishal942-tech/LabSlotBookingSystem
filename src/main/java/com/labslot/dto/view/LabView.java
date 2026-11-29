package com.labslot.dto.view;

import com.labslot.domain.Lab;

/** A lab, with the college it belongs to. The lab's college must already be loaded. */
public record LabView(Long id, String name, int capacity, Long collegeId, String collegeName, String collegeLocation) {

    public static LabView of(Lab lab) {
        return new LabView(lab.getId(), lab.getName(), lab.getCapacity(),
                lab.getCollege().getId(), lab.getCollege().getName(), lab.getCollege().getLocation());
    }
}
