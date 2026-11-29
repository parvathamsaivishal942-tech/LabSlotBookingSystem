package com.labslot.dto.view;

import com.labslot.domain.AppUser;
import com.labslot.domain.College;
import com.labslot.domain.CollegeStatus;

/**
 * One row on the main admin's college list. contactName and contactEmail are null for colleges
 * the main admin added directly, which have no college account.
 */
public record AdminCollegeView(Long id, String name, String location, CollegeStatus status, long labCount,
        String contactName, String contactEmail) {

    public static AdminCollegeView of(College college, long labCount, AppUser account) {
        return new AdminCollegeView(college.getId(), college.getName(), college.getLocation(), college.getStatus(),
                labCount, account == null ? null : account.getName(), account == null ? null : account.getEmail());
    }

    public boolean hasAccount() {
        return contactEmail != null;
    }
}
