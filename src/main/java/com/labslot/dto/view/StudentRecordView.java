package com.labslot.dto.view;

import java.util.List;

/** Everything the main admin needs to judge a student fairly (D-28): every booking, report and block. */
public record StudentRecordView(Long id, String name, String email, String homeCollege,
        List<BookingView> bookings, List<ReportView> reports, List<BlockView> blocks, BlockView activeBlock) {

    public boolean isBlocked() {
        return activeBlock != null;
    }
}
