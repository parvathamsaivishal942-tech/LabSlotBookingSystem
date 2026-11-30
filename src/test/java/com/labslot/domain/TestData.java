package com.labslot.domain;

import java.time.LocalDate;
import java.time.LocalTime;

/** Small builders so each test reads like a sentence. Ids stay null: these objects are never saved. */
final class TestData {

    static final LocalDate SLOT_DATE = LocalDate.of(2030, 1, 10);
    static final LocalTime START = LocalTime.of(10, 0);
    static final LocalTime END = LocalTime.of(12, 0);

    private TestData() {
    }

    static College college(String name) {
        return new College(name, "Hyderabad");
    }

    static Lab lab(int capacity) {
        return new Lab(college("Example Institute of Technology"), "Physics Lab", capacity);
    }

    static Slot slot(int seats) {
        return new Slot(lab(Math.max(seats, 1)), SLOT_DATE, START, END, seats);
    }

    static AppUser student(String name) {
        return AppUser.student(name, name.toLowerCase() + "@cmr.edu", "{bcrypt}hash", college("CMR Engineering College"));
    }

    static AppUser collegeAccount() {
        return AppUser.collegeAccount("Lab Coordinator", "labs@eit.local", "{bcrypt}hash", college("Example Institute of Technology"));
    }

    static AppUser admin() {
        return AppUser.admin("Admin", "admin@labslot.local", "{bcrypt}hash");
    }
}
