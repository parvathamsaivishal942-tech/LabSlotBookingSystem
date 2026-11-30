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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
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
import com.labslot.service.BookingService;

/** Phase 10: a college manages its own labs and slots and decides its own requests (D-24, D-26, R13, R14). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CollegePagesTest {

    @Autowired private MockMvc mvc;
    @Autowired private CollegeRepository colleges;
    @Autowired private LabRepository labs;
    @Autowired private SlotRepository slots;
    @Autowired private AppUserRepository users;
    @Autowired private BookingRepository bookings;
    @Autowired private BookingService bookingService;

    private College eit;
    private Lab eitPhysics;
    private Slot slot;
    private Booking booking;
    private AppUserDetails eitAccount;
    private AppUserDetails cmrAccount;

    @BeforeEach
    void setUp() {
        List<College> all = colleges.findAllByOrderByNameAsc();
        College cmr = all.get(0);
        eit = all.get(1);
        eitPhysics = labs.save(new Lab(eit, "Physics Lab", 30));
        slot = slots.save(new Slot(eitPhysics, LocalDate.of(2030, 12, 6), LocalTime.of(10, 0), LocalTime.of(12, 0), 30));
        AppUser priya = users.save(AppUser.student("Priya Sharma", "priya@cmr.edu", "{bcrypt}x", cmr));
        eitAccount = new AppUserDetails(users.save(AppUser.collegeAccount("EIT Coordinator", "labs@eit.local", "{bcrypt}x", eit)));
        cmrAccount = new AppUserDetails(users.save(AppUser.collegeAccount("CMR Coordinator", "labs@cmr.local", "{bcrypt}x", cmr)));
        booking = bookingService.book(priya.getId(), slot.getId());
    }

    // ---------- requests ----------

    @Test
    void requestsShowOnlyThisCollegesLabs() throws Exception {
        mvc.perform(get("/college/bookings").with(user(eitAccount)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Priya Sharma")))
                .andExpect(content().string(containsString("Pending (1)")))
                .andExpect(content().string(containsString(">Approve</button>")))
                .andExpect(content().string(containsString("title=\"1 waiting for your decision\"")));

        mvc.perform(get("/college/bookings").with(user(cmrAccount)))
                .andExpect(content().string(not(containsString("Priya Sharma"))))
                .andExpect(content().string(containsString("Pending (0)")));
    }

    @Test
    void approveChangesTheStatusAndReturnsToTheSameFilter() throws Exception {
        mvc.perform(post("/college/bookings/{id}/approve", booking.getId()).param("status", "PENDING")
                        .with(user(eitAccount)).with(csrf()))
                .andExpect(redirectedUrl("/college/bookings?status=PENDING"))
                .andExpect(flash().attribute("message", containsString("approved")));

        Booking saved = bookings.findById(booking.getId()).orElseThrow();
        assertThat(saved.getStatus()).isEqualTo(BookingStatus.APPROVED);
        assertThat(saved.getDecidedBy().getId()).isEqualTo(eitAccount.getId());
    }

    @Test
    void rejectFreesTheSeat() throws Exception {
        mvc.perform(post("/college/bookings/{id}/reject", booking.getId()).with(user(eitAccount)).with(csrf()))
                .andExpect(redirectedUrl("/college/bookings?status=PENDING"))
                .andExpect(flash().attribute("message", containsString("rejected")));

        assertThat(bookings.findById(booking.getId()).orElseThrow().getStatus()).isEqualTo(BookingStatus.REJECTED);
        assertThat(slots.findById(slot.getId()).orElseThrow().getAvailableSeats()).isEqualTo(30);
    }

    @Test
    void decidingTwiceShowsAMessageInsteadOfAnError() throws Exception {
        mvc.perform(post("/college/bookings/{id}/reject", booking.getId()).with(user(eitAccount)).with(csrf()));

        mvc.perform(post("/college/bookings/{id}/approve", booking.getId()).with(user(eitAccount)).with(csrf()))
                .andExpect(redirectedUrl("/college/bookings?status=PENDING"))
                .andExpect(flash().attribute("error", containsString("Only pending")));
    }

    /** R13: CMR can't decide a request for EIT's lab. It gets a 404, as if the request didn't exist. */
    @Test
    void anotherCollegeCannotDecide() throws Exception {
        mvc.perform(post("/college/bookings/{id}/approve", booking.getId()).with(user(cmrAccount)).with(csrf()))
                .andExpect(status().isNotFound());
        assertThat(bookings.findById(booking.getId()).orElseThrow().getStatus()).isEqualTo(BookingStatus.PENDING);
    }

    @Test
    void aSuspendedCollegeSeesTheInactivePage() throws Exception {
        eit.suspend();

        mvc.perform(get("/college/bookings").with(user(eitAccount)))
                .andExpect(status().isForbidden())
                .andExpect(content().string(containsString("t active right now")));
        mvc.perform(post("/college/bookings/{id}/approve", booking.getId()).with(user(eitAccount)).with(csrf()))
                .andExpect(status().isForbidden());
        assertThat(bookings.findById(booking.getId()).orElseThrow().getStatus()).isEqualTo(BookingStatus.PENDING);
    }

    // ---------- labs and slots ----------

    @Test
    void myLabsListsOnlyThisCollegesLabs() throws Exception {
        mvc.perform(get("/college/labs").with(user(eitAccount)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Physics Lab")));
        mvc.perform(get("/college/labs").with(user(cmrAccount)))
                .andExpect(content().string(not(containsString("Physics Lab"))))
                .andExpect(content().string(containsString("Add your first lab")));
    }

    @Test
    void aCollegeAddsALabThatStudentsCanSeeImmediately() throws Exception {
        mvc.perform(post("/college/labs").with(user(eitAccount)).with(csrf())
                        .param("name", "Robotics Lab").param("capacity", "16"))
                .andExpect(redirectedUrl("/college/labs"))
                .andExpect(flash().attribute("message", containsString("students can see it now")));

        assertThat(labs.existsByCollegeIdAndNameIgnoreCase(eit.getId(), "robotics lab")).isTrue();

        mvc.perform(post("/college/labs").with(user(eitAccount)).with(csrf())
                        .param("name", "physics lab").param("capacity", "16"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrorCode("form", "name", "rule"));
    }

    @Test
    void aCollegeAddsSlotsOnlyToItsOwnLabs() throws Exception {
        mvc.perform(post("/college/slots").with(user(eitAccount)).with(csrf())
                        .param("labId", eitPhysics.getId().toString()).param("date", "2030-12-06")
                        .param("startTime", "14:00").param("endTime", "16:00").param("seats", "20"))
                .andExpect(redirectedUrl("/college/labs"))
                .andExpect(flash().attribute("message", "Slot added: Physics Lab, Fri 6 Dec, 14:00 – 16:00."));

        mvc.perform(post("/college/slots").with(user(cmrAccount)).with(csrf())
                        .param("labId", eitPhysics.getId().toString()).param("date", "2030-12-07")
                        .param("startTime", "14:00").param("endTime", "16:00").param("seats", "20"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrorCode("form", "labId", "rule"));

        mvc.perform(post("/college/slots").with(user(eitAccount)).with(csrf())
                        .param("labId", eitPhysics.getId().toString()).param("date", "2030-12-06")
                        .param("startTime", "16:00").param("endTime", "15:00").param("seats", "20"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "endTime"));
    }

    @Test
    void slotFormOffersOnlyThisCollegesLabs() throws Exception {
        labs.save(new Lab(colleges.findAllByOrderByNameAsc().get(0), "CMR Secret Lab", 10));

        mvc.perform(get("/college/slots/new").with(user(eitAccount)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Physics Lab (30 seats)")))
                .andExpect(content().string(not(containsString("CMR Secret Lab"))));
    }

    @Test
    void dashboardLinksToTheCollegePages() throws Exception {
        mvc.perform(get("/college").with(user(eitAccount)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Review requests")))
                .andExpect(content().string(containsString("aria-current=\"page\">Dashboard")));
    }
}
