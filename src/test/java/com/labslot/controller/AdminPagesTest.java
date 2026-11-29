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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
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

/** Admin pages render, and approve, reject and the add forms work. Slots are in 2030, so always upcoming. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AdminPagesTest {

    @Autowired private MockMvc mvc;
    @Autowired private CollegeRepository colleges;
    @Autowired private LabRepository labs;
    @Autowired private SlotRepository slots;
    @Autowired private AppUserRepository users;
    @Autowired private BookingRepository bookings;
    @Autowired private BookingService bookingService;

    private Lab eitPhysics;
    private Slot slot;
    private Booking booking;
    private AppUserDetails admin;

    @BeforeEach
    void setUp() {
        List<College> all = colleges.findAllByOrderByNameAsc();
        eitPhysics = labs.save(new Lab(all.get(1), "Physics Lab", 30));
        slot = slots.save(new Slot(eitPhysics, LocalDate.of(2030, 12, 6), LocalTime.of(10, 0), LocalTime.of(12, 0), 30));
        AppUser priya = users.save(AppUser.student("Priya Sharma", "priya@cmr.edu", "{bcrypt}x", all.get(0)));
        admin = new AppUserDetails(users.save(AppUser.admin("Admin", "admin@labslot.local", "{bcrypt}x")));
        booking = bookingService.book(priya.getId(), slot.getId());
    }

    @Test
    void pendingRequestsShowTheStudentAndTheirCollege() throws Exception {
        mvc.perform(get("/admin/bookings").with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Priya Sharma")))
                .andExpect(content().string(containsString("CMR Engineering College")))
                .andExpect(content().string(containsString("Pending (1)")))
                .andExpect(content().string(containsString("29 of 30")))
                .andExpect(content().string(containsString(">Approve</button>")));
    }

    @Test
    void approveChangesTheStatusAndReturnsToTheSameFilter() throws Exception {
        mvc.perform(post("/admin/bookings/{id}/approve", booking.getId()).param("status", "PENDING")
                        .with(user(admin)).with(csrf()))
                .andExpect(redirectedUrl("/admin/bookings?status=PENDING"))
                .andExpect(flash().attribute("message", containsString("approved")));

        assertThat(bookings.findById(booking.getId()).orElseThrow().getStatus()).isEqualTo(BookingStatus.APPROVED);

        mvc.perform(get("/admin/bookings").param("status", "APPROVED").with(user(admin)))
                .andExpect(content().string(containsString("Priya Sharma")))
                .andExpect(content().string(not(containsString(">Approve</button>"))));
    }

    @Test
    void rejectFreesTheSeat() throws Exception {
        mvc.perform(post("/admin/bookings/{id}/reject", booking.getId()).with(user(admin)).with(csrf()))
                .andExpect(redirectedUrl("/admin/bookings?status=PENDING"))
                .andExpect(flash().attribute("message", containsString("rejected")));

        assertThat(bookings.findById(booking.getId()).orElseThrow().getStatus()).isEqualTo(BookingStatus.REJECTED);
        assertThat(slots.findById(slot.getId()).orElseThrow().getAvailableSeats()).isEqualTo(30);
    }

    @Test
    void decidingTwiceShowsAMessageInsteadOfAnError() throws Exception {
        mvc.perform(post("/admin/bookings/{id}/reject", booking.getId()).with(user(admin)).with(csrf()));

        mvc.perform(post("/admin/bookings/{id}/approve", booking.getId()).with(user(admin)).with(csrf()))
                .andExpect(redirectedUrl("/admin/bookings?status=PENDING"))
                .andExpect(flash().attribute("error", containsString("Only pending")));
    }

    @Test
    void unknownStatusFilterFallsBackToPending() throws Exception {
        mvc.perform(get("/admin/bookings").param("status", "nonsense").with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(model().attribute("filter", "PENDING"));
    }

    @Test
    void labsPageGroupsLabsByCollege() throws Exception {
        mvc.perform(get("/admin/labs").with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Example Institute of Technology")))
                .andExpect(content().string(containsString("Physics Lab")));
    }

    private MockHttpServletRequestBuilder slotPost(Map<String, String> overrides) {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("labId", eitPhysics.getId().toString());
        fields.put("date", "2030-12-06");
        fields.put("startTime", "14:00");
        fields.put("endTime", "16:00");
        fields.put("seats", "30");
        fields.putAll(overrides);
        MockHttpServletRequestBuilder request = post("/admin/slots").with(user(admin)).with(csrf());
        fields.forEach(request::param);
        return request;
    }

    @Test
    void validSlotIsAddedAndAnnounced() throws Exception {
        mvc.perform(slotPost(Map.of()))
                .andExpect(redirectedUrl("/admin/labs"))
                .andExpect(flash().attribute("message", "Slot added: Physics Lab, Fri 6 Dec, 14:00 – 16:00."));
        assertThat(slots.countByLabIdAndDateGreaterThanEqual(eitPhysics.getId(), LocalDate.of(2030, 1, 1))).isEqualTo(2);
    }

    @Test
    void slotFormShowsEachProblemUnderItsField() throws Exception {
        mvc.perform(slotPost(Map.of("startTime", "16:00", "endTime", "14:00")))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "endTime"))
                .andExpect(content().string(containsString("End time must be after start time.")));

        mvc.perform(slotPost(Map.of("seats", "40")))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrorCode("form", "seats", "rule"))
                .andExpect(content().string(containsString("Physics Lab has only 30 seats.")));

        mvc.perform(slotPost(Map.of("startTime", "11:00", "endTime", "13:00")))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrorCode("form", "startTime", "rule"));
    }

    @Test
    void labFormAddsALab() throws Exception {
        Long eitId = colleges.findAllByOrderByNameAsc().get(1).getId();
        mvc.perform(post("/admin/labs").with(user(admin)).with(csrf())
                        .param("collegeId", eitId.toString()).param("name", "Robotics Lab").param("capacity", "16"))
                .andExpect(redirectedUrl("/admin/labs"));
        assertThat(labs.existsByCollegeIdAndNameIgnoreCase(eitId, "robotics lab")).isTrue();
    }

    @Test
    void collegeFormRefusesADuplicateName() throws Exception {
        mvc.perform(post("/admin/colleges").with(user(admin)).with(csrf())
                        .param("name", "CMR Engineering College").param("location", "Hyderabad"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrorCode("form", "name", "rule"));
    }

    @Test
    void formPagesRender() throws Exception {
        mvc.perform(get("/admin/colleges").with(user(admin))).andExpect(status().isOk());
        mvc.perform(get("/admin/labs/new").with(user(admin))).andExpect(status().isOk());
        mvc.perform(get("/admin/slots/new").param("labId", eitPhysics.getId().toString()).with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Physics Lab · Example Institute of Technology (30 seats)")));
    }
}
