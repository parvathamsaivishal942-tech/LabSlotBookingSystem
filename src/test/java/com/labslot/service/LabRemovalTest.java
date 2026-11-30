package com.labslot.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.labslot.FixedClockConfig;
import com.labslot.domain.AppUser;
import com.labslot.domain.Booking;
import com.labslot.domain.BookingStatus;
import com.labslot.domain.College;
import com.labslot.domain.Lab;
import com.labslot.domain.LabStatus;
import com.labslot.domain.Slot;
import com.labslot.dto.SlotForm;
import com.labslot.exception.BookingRuleException;
import com.labslot.exception.FieldRuleException;
import com.labslot.exception.NotFoundException;
import com.labslot.exception.RuleException;
import com.labslot.repository.AppUserRepository;
import com.labslot.repository.BookingRepository;
import com.labslot.repository.CollegeRepository;
import com.labslot.repository.LabRepository;
import com.labslot.repository.SlotRepository;
import com.labslot.security.AppUserDetails;

/**
 * Phase 11: removing a lab (D-27). Deleted if it never had a booking (R16); otherwise archived,
 * with upcoming bookings cancelled with a reason and seats returned (R15). "Now" is 1 Jan 2030, 09:00.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(FixedClockConfig.class)
@Transactional
class LabRemovalTest {

    private static final LocalDate LATER = LocalDate.of(2030, 1, 10);

    @Autowired private MockMvc mvc;
    @Autowired private LabRemovalService labRemoval;
    @Autowired private BookingService bookingService;
    @Autowired private CatalogService catalog;
    @Autowired private AdminCatalogService adminCatalog;
    @Autowired private CollegeRepository colleges;
    @Autowired private LabRepository labs;
    @Autowired private SlotRepository slots;
    @Autowired private AppUserRepository users;
    @Autowired private BookingRepository bookings;

    private College eit;
    private Lab physics;
    private Slot later;
    private AppUser priya;
    private AppUser ravi;
    private AppUser admin;
    private AppUser eitAccount;
    private AppUser cmrAccount;

    @BeforeEach
    void setUp() {
        List<College> all = colleges.findAllByOrderByNameAsc();
        College cmr = all.get(0);
        eit = all.get(1);
        physics = labs.save(new Lab(eit, "Physics Lab", 30));
        later = slots.save(new Slot(physics, LATER, LocalTime.of(10, 0), LocalTime.of(12, 0), 30));
        priya = users.save(AppUser.student("Priya", "priya@cmr.edu", "{bcrypt}x", cmr));
        ravi = users.save(AppUser.student("Ravi", "ravi@cmr.edu", "{bcrypt}x", cmr));
        admin = users.save(AppUser.admin("Admin", "admin@labslot.local", "{bcrypt}x"));
        eitAccount = users.save(AppUser.collegeAccount("EIT Coordinator", "labs@eit.local", "{bcrypt}x", eit));
        cmrAccount = users.save(AppUser.collegeAccount("CMR Coordinator", "labs@cmr.local", "{bcrypt}x", cmr));
    }

    private Booking statusOf(Booking b) {
        return bookings.findById(b.getId()).orElseThrow();
    }

    @Test
    void r16_aLabThatNeverHadABookingIsDeletedWithItsSlots() {
        LabRemovalService.Result result = labRemoval.removeByAdmin(admin.getId(), physics.getId());

        assertThat(result.deleted()).isTrue();
        assertThat(result.message()).contains("had no bookings, so it was deleted");
        assertThat(labs.findById(physics.getId())).isEmpty();
        assertThat(slots.findById(later.getId())).isEmpty();
    }

    @Test
    void r15_archivingCancelsUpcomingBookingsWithAReasonAndKeepsPastOnes() {
        Booking pending = bookingService.book(priya.getId(), later.getId());
        Booking approved = bookingService.book(ravi.getId(), later.getId());
        bookingService.approve(eitAccount.getId(), approved.getId());
        // A slot that already started this morning: its booking is history and stays as it is.
        Slot started = slots.save(new Slot(physics, LocalDate.of(2030, 1, 1), LocalTime.of(8, 0), LocalTime.of(10, 0), 30));
        Booking past = bookings.save(Booking.pending(priya, started, FixedClockConfig.NOW.minusDays(1)));

        LabRemovalService.Result result = labRemoval.removeByAdmin(admin.getId(), physics.getId());

        assertThat(result.deleted()).isFalse();
        assertThat(result.cancelledBookings()).isEqualTo(2);
        assertThat(result.message()).contains("2 upcoming bookings were cancelled");

        Lab archived = labs.findById(physics.getId()).orElseThrow();
        assertThat(archived.getStatus()).isEqualTo(LabStatus.ARCHIVED);
        assertThat(archived.getArchivedBy().getId()).isEqualTo(admin.getId());
        assertThat(archived.getArchivedAt()).isEqualTo(FixedClockConfig.NOW);

        assertThat(statusOf(pending).getStatus()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(statusOf(pending).getCancelReason()).isEqualTo("This lab was removed by the main admin.");
        assertThat(statusOf(approved).getStatus()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(slots.findById(later.getId()).orElseThrow().getAvailableSeats()).isEqualTo(30);
        assertThat(statusOf(past).getStatus()).isEqualTo(BookingStatus.PENDING);
    }

    @Test
    void anArchivedLabIsHiddenFromStudentsAndCannotBeBookedOrGetNewSlots() {
        bookings.save(Booking.pending(ravi, later, FixedClockConfig.NOW.minusDays(1)));
        labRemoval.removeByAdmin(admin.getId(), physics.getId());

        assertThat(catalog.labsAt(eit.getId(), priya.getId()).labs()).isEmpty();
        assertThat(catalog.collegesFor(priya.getId()).get(0).labCount()).isZero();
        assertThatThrownBy(() -> catalog.slotsFor(physics.getId(), priya.getId())).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> bookingService.book(priya.getId(), later.getId()))
                .isInstanceOf(BookingRuleException.class).hasMessageContaining("removed");

        SlotForm form = new SlotForm();
        form.setLabId(physics.getId());
        form.setDate(LATER);
        form.setStartTime(LocalTime.of(14, 0));
        form.setEndTime(LocalTime.of(16, 0));
        form.setSeats(10);
        assertThatThrownBy(() -> adminCatalog.createSlot(form)).isInstanceOf(FieldRuleException.class);

        assertThat(adminCatalog.labsByCollege()).anySatisfy(g ->
                assertThat(g.labs()).anySatisfy(row -> {
                    assertThat(row.name()).isEqualTo("Physics Lab");
                    assertThat(row.archived()).isTrue();
                }));
    }

    @Test
    void aCollegeRemovesOnlyItsOwnLabsAndNamesItselfInTheReason() {
        Booking booking = bookingService.book(priya.getId(), later.getId());

        assertThatThrownBy(() -> labRemoval.removeByCollege(cmrAccount.getId(), physics.getId()))
                .isInstanceOf(NotFoundException.class);
        assertThat(labs.findById(physics.getId()).orElseThrow().isActive()).isTrue();

        labRemoval.removeByCollege(eitAccount.getId(), physics.getId());

        assertThat(statusOf(booking).getCancelReason()).isEqualTo("This lab was removed by Example Institute of Technology.");
    }

    @Test
    void removingTwiceIsRefused() {
        bookingService.book(priya.getId(), later.getId());
        labRemoval.removeByAdmin(admin.getId(), physics.getId());

        assertThatThrownBy(() -> labRemoval.removeByAdmin(admin.getId(), physics.getId()))
                .isInstanceOf(RuleException.class).hasMessageContaining("already removed");
    }

    // ---------- through the web ----------

    @Test
    void studentsSeeTheReasonAndNoBookAgainLink() throws Exception {
        bookingService.book(priya.getId(), later.getId());

        mvc.perform(post("/admin/labs/{id}/remove", physics.getId()).with(user(new AppUserDetails(admin))).with(csrf()))
                .andExpect(redirectedUrl("/admin/labs"))
                .andExpect(flash().attribute("message", containsString("1 upcoming booking was cancelled")));

        mvc.perform(get("/bookings").with(user(new AppUserDetails(priya))))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("This lab was removed by the main admin.")))
                .andExpect(content().string(not(containsString(">Book again</a>"))));

        mvc.perform(get("/admin/labs").with(user(new AppUserDetails(admin))))
                .andExpect(content().string(containsString(">Removed</span>")));
    }

    @Test
    void collegeRemoveButtonAndPermissions() throws Exception {
        mvc.perform(get("/college/labs").with(user(new AppUserDetails(eitAccount))))
                .andExpect(content().string(containsString("data-bs-target=\"#removeLabModal\"")));

        mvc.perform(post("/college/labs/{id}/remove", physics.getId()).with(user(new AppUserDetails(cmrAccount))).with(csrf()))
                .andExpect(status().isNotFound());
        mvc.perform(post("/admin/labs/{id}/remove", physics.getId()).with(user(new AppUserDetails(eitAccount))).with(csrf()))
                .andExpect(status().isForbidden());

        mvc.perform(post("/college/labs/{id}/remove", physics.getId()).with(user(new AppUserDetails(eitAccount))).with(csrf()))
                .andExpect(redirectedUrl("/college/labs"))
                .andExpect(flash().attribute("message", containsString("had no bookings, so it was deleted")));
    }
}
