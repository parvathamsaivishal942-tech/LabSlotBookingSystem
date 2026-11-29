package com.labslot.dto.view;

import com.labslot.domain.College;

/** A college card on the "Find a lab" page. */
public record CollegeView(Long id, String name, String location, long labCount) {

    public static CollegeView of(College college, long labCount) {
        return new CollegeView(college.getId(), college.getName(), college.getLocation(), labCount);
    }
}
