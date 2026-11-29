package com.labslot;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/** The whole app starts: configuration, security, Flyway and Hibernate validation all agree. */
@SpringBootTest
@ActiveProfiles("test")
class LabSlotBookingApplicationTests {

    @Test
    void contextLoads() {
    }
}
