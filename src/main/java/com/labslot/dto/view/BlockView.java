package com.labslot.dto.view;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.labslot.domain.StudentBlock;

/**
 * A block, for the admin's student record and the student's own notice. The student's notice shows only
 * reason and lastDay (R21): never the report, the reporting college or who blocked them.
 */
public record BlockView(Long id, String reason, LocalDateTime startsAt, LocalDateTime endsAt,
        LocalDateTime liftedAt, boolean active) {

    public static BlockView of(StudentBlock block, LocalDateTime now) {
        return new BlockView(block.getId(), block.getReason(), block.getStartsAt(), block.getEndsAt(),
                block.getLiftedAt(), block.isActiveAt(now));
    }

    /** The last day the block covers; null for "until unblocked". The block ends at midnight after it. */
    public LocalDate getLastDay() {
        return endsAt == null ? null : endsAt.toLocalDate().minusDays(1);
    }
}
