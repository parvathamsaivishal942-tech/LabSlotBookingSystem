package com.labslot.domain;

/** A lab is ACTIVE until it's removed. A removed lab that had bookings is ARCHIVED, not deleted (D-27). */
public enum LabStatus {
    ACTIVE,
    ARCHIVED
}
