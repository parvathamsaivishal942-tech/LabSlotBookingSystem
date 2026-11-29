package com.labslot.dto.view;

/** Everything the student home page shows. nextSession is null when there's no upcoming approved booking. */
public record StudentHomeView(String name, String collegeName, long upcomingApproved, long pending,
        long labsAvailable, long collegesAvailable, BookingView nextSession) {
}
