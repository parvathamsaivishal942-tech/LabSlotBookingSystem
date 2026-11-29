package com.labslot.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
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
import com.labslot.service.BookingService;

/** Friendly error pages (S10, bug B6), web-level ownership (R6) and the highlighted navbar link. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ErrorAndNavigationTest {

    @Autowired private MockMvc mvc;
    @Autowired private CollegeRepository colleges;
    @Autowired private LabRepository labs;
    @Autowired private SlotRepository slots;
    @Autowired private AppUserRepository users;
    @Autowired private BookingRepository bookings;
    @Autowired private BookingService bookingService;

    private AppUserDetails priya;
    private AppUserDetails ravi;
    private Booking priyasBooking;

    @BeforeEach
    void setUp() {
        List<College> all = colleges.findAllByOrderByNameAsc();
        Lab lab = labs.save(new Lab(all.get(1), "Physics Lab", 30));
        Slot slot = slots.save(new Slot(lab, LocalDate.of(2030, 12, 6), LocalTime.of(10, 0), LocalTime.of(12, 0), 30));
        AppUser p = users.save(AppUser.student("Priya Sharma", "priya@cmr.edu", "{bcrypt}x", all.get(0)));
        AppUser r = users.save(AppUser.student("Ravi Kumar", "ravi@cmr.edu", "{bcrypt}x", all.get(0)));
        priya = new AppUserDetails(p);
        ravi = new AppUserDetails(r);
        priyasBooking = bookingService.book(p.getId(), slot.getId());
    }

    @Test
    void forbiddenPagesShowAFriendly403() throws Exception {
        mvc.perform(get("/admin/bookings").with(user(priya)))
                .andExpect(status().isForbidden());
        // MockMvc doesn't forward to the error page itself, so render it the way Spring Boot would.
        mvc.perform(get("/error").accept(MediaType.TEXT_HTML).with(user(priya))
                        .requestAttr("jakarta.servlet.error.status_code", 403))
                .andExpect(content().string(containsString("t open this page")))
                .andExpect(content().string(not(containsString("Whitelabel"))));
    }

    @Test
    void serverErrorsShowAFriendly500WithoutDetails() throws Exception {
        mvc.perform(get("/error").accept(MediaType.TEXT_HTML).with(user(priya))
                        .requestAttr("jakarta.servlet.error.status_code", 500)
                        .requestAttr("jakarta.servlet.error.exception", new IllegalStateException("secret detail")))
                .andExpect(content().string(containsString("Something went wrong on our side")))
                .andExpect(content().string(not(containsString("secret detail"))))
                .andExpect(content().string(not(containsString("IllegalStateException"))));
    }

    /** R6 through the web: Ravi can't cancel Priya's booking, even with a valid form. */
    @Test
    void studentsCannotCancelSomeoneElsesBooking() throws Exception {
        mvc.perform(post("/bookings/{id}/cancel", priyasBooking.getId()).with(user(ravi)).with(csrf()))
                .andExpect(status().isNotFound());

        assertThat(bookings.findById(priyasBooking.getId()).orElseThrow().getStatus())
                .isEqualTo(BookingStatus.PENDING);
    }

    @Test
    void navbarHighlightsTheCurrentSection() throws Exception {
        mvc.perform(get("/bookings").with(user(priya)))
                .andExpect(content().string(containsString("aria-current=\"page\">My bookings")))
                .andExpect(content().string(not(containsString("aria-current=\"page\">Find a lab"))));
        mvc.perform(get("/labs/0/slots").with(user(priya))); // any lab page counts as "Find a lab"
        mvc.perform(get("/colleges").with(user(priya)))
                .andExpect(content().string(containsString("aria-current=\"page\">Find a lab")));
    }
}
