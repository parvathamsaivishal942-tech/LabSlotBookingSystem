package com.labslot.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.labslot.domain.AppUser;
import com.labslot.domain.Booking;
import com.labslot.domain.BookingStatus;
import com.labslot.domain.College;
import com.labslot.domain.Lab;
import com.labslot.domain.Slot;
import com.labslot.repository.AppUserRepository;
import com.labslot.repository.BookingRepository;
import com.labslot.repository.CollegeRepository;
import com.labslot.repository.LabRepository;
import com.labslot.repository.SlotRepository;
import com.labslot.security.AppUserDetails;

/** The student pages render, and the Book and Cancel buttons do what they say. Slots are in 2030, so always upcoming. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class StudentPagesTest {

    @Autowired private MockMvc mvc;
    @Autowired private CollegeRepository colleges;
    @Autowired private LabRepository labs;
    @Autowired private SlotRepository slots;
    @Autowired private AppUserRepository users;
    @Autowired private BookingRepository bookings;

    private College cmr;
    private Lab eitPhysics;
    private Slot slot;
    private AppUserDetails priya;

    @BeforeEach
    void setUp() {
        List<College> all = colleges.findAllByOrderByNameAsc();
        cmr = all.get(0);
        eitPhysics = labs.save(new Lab(all.get(1), "Physics Lab", 30));
        slot = slots.save(new Slot(eitPhysics, LocalDate.of(2030, 12, 6), LocalTime.of(10, 0), LocalTime.of(12, 0), 30));
        priya = new AppUserDetails(users.save(AppUser.student("Priya Sharma", "priya@cmr.edu", "{bcrypt}x", cmr)));
    }

    @Test
    void homePageShowsTheStudentsSummary() throws Exception {
        mvc.perform(get("/student").with(user(priya)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Priya Sharma")))
                .andExpect(content().string(containsString("CMR Engineering College")))
                .andExpect(content().string(containsString("Find a lab slot")));
    }

    @Test
    void collegesPageListsOnlyOtherColleges() throws Exception {
        mvc.perform(get("/colleges").with(user(priya)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Example Institute of Technology")))
                .andExpect(content().string(not(containsString("CMR Engineering College</h2>"))));
    }

    @Test
    void typingTheOwnCollegeUrlRedirectsWithAMessage() throws Exception {
        mvc.perform(get("/colleges/{id}/labs", cmr.getId()).with(user(priya)))
                .andExpect(redirectedUrl("/colleges"))
                .andExpect(flash().attribute("error", containsString("own college")));
    }

    @Test
    void slotsPageShowsReadableDatesAndABookButton() throws Exception {
        mvc.perform(get("/labs/{id}/slots", eitPhysics.getId()).with(user(priya)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Fri 6 Dec 2030")))
                .andExpect(content().string(containsString("10:00 – 12:00")))
                .andExpect(content().string(containsString("30 of 30")))
                .andExpect(content().string(containsString(">Book</button>")));
    }

    @Test
    void bookingSendsTheStudentToMyBookingsWithTheNewRequest() throws Exception {
        mvc.perform(post("/slots/{id}/book", slot.getId()).param("labId", eitPhysics.getId().toString())
                        .with(user(priya)).with(csrf()))
                .andExpect(redirectedUrl("/bookings"))
                .andExpect(flash().attribute("message", containsString("Booking request sent")));

        mvc.perform(get("/bookings").with(user(priya)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Pending")))
                .andExpect(content().string(containsString("Cancel booking")));

        mvc.perform(get("/labs/{id}/slots", eitPhysics.getId()).with(user(priya)))
                .andExpect(content().string(containsString("You requested this")))
                .andExpect(content().string(containsString("29 of 30")));
    }

    @Test
    void aRefusedBookingGoesBackToTheSlotListWithTheReason() throws Exception {
        mvc.perform(post("/slots/{id}/book", slot.getId()).param("labId", eitPhysics.getId().toString())
                .with(user(priya)).with(csrf()));

        mvc.perform(post("/slots/{id}/book", slot.getId()).param("labId", eitPhysics.getId().toString())
                        .with(user(priya)).with(csrf()))
                .andExpect(redirectedUrl("/labs/" + eitPhysics.getId() + "/slots"))
                .andExpect(flash().attribute("error", containsString("already requested")));
    }

    @Test
    void cancellingFromMyBookingsFreesTheSeat() throws Exception {
        mvc.perform(post("/slots/{id}/book", slot.getId()).with(user(priya)).with(csrf()));
        Booking booking = bookings.findByStudentIdOrderByCreatedAtDesc(priya.getId()).get(0);

        mvc.perform(post("/bookings/{id}/cancel", booking.getId()).with(user(priya)).with(csrf()))
                .andExpect(redirectedUrl("/bookings"))
                .andExpect(flash().attribute("message", containsString("cancelled")));

        assertThat(bookings.findById(booking.getId()).orElseThrow().getStatus()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(slots.findById(slot.getId()).orElseThrow().getAvailableSeats()).isEqualTo(30);
    }

    @Test
    void bookingWithoutCsrfTokenIsRefused() throws Exception {
        mvc.perform(post("/slots/{id}/book", slot.getId()).with(user(priya)))
                .andExpect(status().isForbidden());
        assertThat(slots.findById(slot.getId()).orElseThrow().getAvailableSeats()).isEqualTo(30);
    }

    @Test
    void unknownOrBrokenLinksShowAFriendly404() throws Exception {
        mvc.perform(get("/labs/{id}/slots", 999_999).with(user(priya)))
                .andExpect(status().isNotFound())
                // Thymeleaf escapes the apostrophe in "couldn't" as &#39;, so match the part after it.
                .andExpect(content().string(containsString("t find that lab.")));
        mvc.perform(get("/labs/abc/slots").with(user(priya)))
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("t look right.")));
    }

    @Test
    void pastTabRendersWithAnEmptyState() throws Exception {
        mvc.perform(get("/bookings").param("view", "past").with(user(priya)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Bookings move here once their slot has started.")));
    }
}
