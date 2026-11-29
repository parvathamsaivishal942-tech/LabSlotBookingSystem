package com.labslot.dto.validation;

import java.time.LocalTime;

/** A form with a start and end time, so {@link EndAfterStart} can check it. */
public interface HasTimeRange {

    LocalTime getStartTime();

    LocalTime getEndTime();
}
