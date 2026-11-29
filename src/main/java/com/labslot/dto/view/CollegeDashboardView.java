package com.labslot.dto.view;

/** What a college account sees on its home page. */
public record CollegeDashboardView(String collegeName, String location, String contactName,
        long labCount, long upcomingSlots, long pendingRequests) {
}
