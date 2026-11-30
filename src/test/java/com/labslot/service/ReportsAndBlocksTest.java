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
import com.labslot.domain.ReportCategory;
import com.labslot.domain.ReportStatus;
import com.labslot.domain.Slot;
import com.labslot.domain.StudentBlock;
import com.labslot.domain.StudentReport;
import com.labslot.dto.BlockForm;
import com.labslot.dto.ReportForm;
import com.labslot.exception.BookingRuleException;
import com.labslot.exception.FieldRuleException;
import com.labslot.exception.NotFoundException;
import com.labslot.exception.RuleException;
import com.labslot.repository.AppUserRepository;
import com.labslot.repository.BookingRepository;
import com.labslot.repository.CollegeRepository;
import com.labslot.repository.LabRepository;
import com.labslot.repository.SlotRepository;
import com.labslot.repository.StudentBlockRepository;
import com.labslot.repository.StudentReportRepository;
import com.labslot.security.AppUserDetails;

/**
 * Phase 12: colleges report students (R17), only the main admin blocks (R18), a block cancels upcoming
 * bookings and stops new ones (R19), timed blocks end by themselves (R20), and students see only the
 * admin's reason (R21). "Now" is 1 Jan 2030, 09:00.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(FixedClockConfig.class)
@Transactional
class ReportsAndBlocksTest {

    private static final String REPORT_TEXT = "Left the soldering station on and argued with the lab assistant.";

    @Autowired private MockMvc mvc;
    @Autowired private ReportService reportService;
    @Autowired private StudentBlockService blockService;
    @Autowired private BookingService bookingService;
    @Autowired private CollegeRepository colleges;
    @Autowired private LabRepository labs;
    @Autowired private SlotRepository slots;
    @Autowired private AppUserRepository users;
    @Autowired private BookingRepository bookings;
    @Autowired private StudentReportRepository reports;
    @Autowired private StudentBlockRepository blocks;

    private Slot startedSlot;
    private Slot futureSlot;
    private Slot otherFutureSlot;
    private AppUser priya;
    private AppUser admin;
    private AppUser eitAccount;
    private AppUser cmrAccount;
    private Booking pastApproved;

    @BeforeEach
    void setUp() {
        List<College> all = colleges.findAllByOrderByNameAsc();
        College cmr = all.get(0);
        College eit = all.get(1);
        Lab physics = labs.save(new Lab(eit, "Physics Lab", 30));
        startedSlot = slots.save(new Slot(physics, LocalDate.of(2030, 1, 1), LocalTime.of(8, 0), LocalTime.of(10, 0), 30));
        futureSlot = slots.save(new Slot(physics, LocalDate.of(2030, 1, 10), LocalTime.of(10, 0), LocalTime.of(12, 0), 30));
        otherFutureSlot = slots.save(new Slot(physics, LocalDate.of(2030, 1, 11), LocalTime.of(10, 0), LocalTime.of(12, 0), 30));
        priya = users.save(AppUser.student("Priya Sharma", "priya@cmr.edu", "{bcrypt}x", cmr));
        admin = users.save(AppUser.admin("Admin", "admin@labslot.local", "{bcrypt}x"));
        eitAccount = users.save(AppUser.collegeAccount("EIT Coordinator", "labs@eit.local", "{bcrypt}x", eit));
        cmrAccount = users.save(AppUser.collegeAccount("CMR Coordinator", "labs@cmr.local", "{bcrypt}x", cmr));

        // An approved session that started this morning: the one a college can report.
        pastApproved = Booking.pending(priya, startedSlot, FixedClockConfig.NOW.minusDays(2));
        pastApproved.approve(eitAccount, FixedClockConfig.NOW.minusDays(2));
        bookings.save(pastApproved);
    }

    private ReportForm reportForm(Long bookingId) {
        ReportForm form = new ReportForm();
        form.setBookingId(bookingId);
        form.setCategory(ReportCategory.MISBEHAVIOUR);
        form.setDescription(REPORT_TEXT);
        return form;
    }

    private BlockForm blockForm(String reason, LocalDate lastDay, Long reportId) {
        BlockForm form = new BlockForm();
        form.setReason(reason);
        form.setLastDay(lastDay);
        form.setReportId(reportId);
        return form;
    }

    // ---------- R17: reports ----------

    @Test
    void aCollegeReportsAnApprovedSessionThatStarted() {
        StudentReport report = reportService.file(eitAccount.getId(), reportForm(pastApproved.getId()));

        assertThat(report.getStatus()).isEqualTo(ReportStatus.OPEN);
        assertThat(report.getStudent().getId()).isEqualTo(priya.getId());
        assertThat(reportService.reportedBookingIds(report.getCollege().getId())).containsExactly(pastApproved.getId());
        assertThat(reportService.openReportCount()).isEqualTo(1);
    }

    @Test
    void r17_onlyApprovedStartedBookingsAtTheirOwnLabsOnce() {
        Booking pending = bookingService.book(priya.getId(), futureSlot.getId());
        assertThatThrownBy(() -> reportService.file(eitAccount.getId(), reportForm(pending.getId())))
                .isInstanceOf(RuleException.class).hasMessageContaining("approved");

        bookingService.approve(eitAccount.getId(), pending.getId());
        assertThatThrownBy(() -> reportService.file(eitAccount.getId(), reportForm(pending.getId())))
                .isInstanceOf(RuleException.class).hasMessageContaining("session has started");

        assertThatThrownBy(() -> reportService.file(cmrAccount.getId(), reportForm(pastApproved.getId())))
                .isInstanceOf(NotFoundException.class);

        reportService.file(eitAccount.getId(), reportForm(pastApproved.getId()));
        assertThatThrownBy(() -> reportService.file(eitAccount.getId(), reportForm(pastApproved.getId())))
                .isInstanceOf(RuleException.class).hasMessageContaining("already reported");
    }

    @Test
    void theAdminCanDismissAReportOnce() {
        StudentReport report = reportService.file(eitAccount.getId(), reportForm(pastApproved.getId()));

        reportService.dismiss(admin.getId(), report.getId(), "Spoke to both sides.");

        StudentReport saved = reports.findById(report.getId()).orElseThrow();
        assertThat(saved.getStatus()).isEqualTo(ReportStatus.DISMISSED);
        assertThat(saved.getAdminNote()).isEqualTo("Spoke to both sides.");
        assertThatThrownBy(() -> reportService.dismiss(admin.getId(), report.getId(), null))
                .isInstanceOf(RuleException.class);
    }

    // ---------- R18, R19: blocking ----------

    @Test
    void r19_blockingCancelsUpcomingBookingsFreesSeatsAndClosesTheReport() {
        Booking pending = bookingService.book(priya.getId(), futureSlot.getId());
        Booking approved = bookingService.book(priya.getId(), otherFutureSlot.getId());
        bookingService.approve(eitAccount.getId(), approved.getId());
        StudentReport report = reportService.file(eitAccount.getId(), reportForm(pastApproved.getId()));

        int cancelled = blockService.block(admin.getId(), priya.getId(), blockForm("Unsafe behaviour in the lab.", null, report.getId()));

        assertThat(cancelled).isEqualTo(2);
        for (Booking b : List.of(pending, approved)) {
            Booking saved = bookings.findById(b.getId()).orElseThrow();
            assertThat(saved.getStatus()).isEqualTo(BookingStatus.CANCELLED);
            assertThat(saved.getCancelReason()).isEqualTo(StudentBlockService.BLOCK_CANCEL_REASON);
        }
        assertThat(slots.findById(futureSlot.getId()).orElseThrow().getAvailableSeats()).isEqualTo(30);
        assertThat(bookings.findById(pastApproved.getId()).orElseThrow().getStatus()).isEqualTo(BookingStatus.APPROVED);
        assertThat(reports.findById(report.getId()).orElseThrow().getStatus()).isEqualTo(ReportStatus.ACTION_TAKEN);
    }

    @Test
    void r19_aBlockedStudentCannotBookAndIsToldWhyAndUntilWhen() {
        blockService.block(admin.getId(), priya.getId(), blockForm("Repeated no-shows.", null, null));
        assertThatThrownBy(() -> bookingService.book(priya.getId(), futureSlot.getId()))
                .isInstanceOf(BookingRuleException.class)
                .hasMessageContaining("Repeated no-shows.")
                .hasMessageContaining("until the main admin lifts it");

        blockService.unblock(admin.getId(), priya.getId());
        blockService.block(admin.getId(), priya.getId(), blockForm("Damaged a microscope.", LocalDate.of(2030, 1, 5), null));
        assertThatThrownBy(() -> bookingService.book(priya.getId(), futureSlot.getId()))
                .isInstanceOf(BookingRuleException.class)
                .hasMessageContaining("until the end of 5 Jan 2030");
    }

    /**
     * Found on MySQL: TIMESTAMP rounds to whole seconds, so a block created at 09:00:00.7 is stored as 09:00:01.
     * It must still count as active at 09:00:00.8. Simulated here with a start slightly after "now".
     */
    @Test
    void aBlockIsActiveImmediatelyEvenIfItsStoredStartRoundedUp() {
        blocks.save(StudentBlock.create(priya, "Rounded start", FixedClockConfig.NOW.plusNanos(500_000_000L),
                null, admin, null));

        assertThat(blockService.activeBlockFor(priya.getId())).isPresent();
        assertThatThrownBy(() -> bookingService.book(priya.getId(), futureSlot.getId()))
                .isInstanceOf(BookingRuleException.class);
    }

    @Test
    void r20_aTimedBlockEndsByItself() {
        blocks.save(StudentBlock.create(priya, "Old block", FixedClockConfig.NOW.minusDays(5),
                FixedClockConfig.NOW.minusDays(1), admin, null));

        assertThat(blockService.activeBlockFor(priya.getId())).isEmpty();
        assertThat(bookingService.book(priya.getId(), futureSlot.getId()).getStatus()).isEqualTo(BookingStatus.PENDING);
    }

    @Test
    void blockRulesForDatesRepeatsAndUnblocking() {
        assertThatThrownBy(() -> blockService.block(admin.getId(), priya.getId(), blockForm("x", LocalDate.of(2029, 12, 31), null)))
                .isInstanceOf(FieldRuleException.class).extracting("field").isEqualTo("lastDay");
        assertThatThrownBy(() -> blockService.unblock(admin.getId(), priya.getId()))
                .isInstanceOf(RuleException.class).hasMessageContaining("isn't blocked");

        blockService.block(admin.getId(), priya.getId(), blockForm("First", null, null));
        assertThatThrownBy(() -> blockService.block(admin.getId(), priya.getId(), blockForm("Second", null, null)))
                .isInstanceOf(RuleException.class).hasMessageContaining("already blocked");

        blockService.unblock(admin.getId(), priya.getId());
        assertThat(bookingService.book(priya.getId(), futureSlot.getId())).isNotNull();
        assertThat(blockService.record(priya.getId()).blocks()).hasSize(1);
    }

    @Test
    void r18_onlyStudentsCanBeBlockedAndOnlyByTheMainAdmin() {
        assertThatThrownBy(() -> blockService.block(admin.getId(), eitAccount.getId(), blockForm("x", null, null)))
                .isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> blockService.block(eitAccount.getId(), priya.getId(), blockForm("x", null, null)))
                .isInstanceOf(NotFoundException.class);
    }

    // ---------- through the web ----------

    /** R21: the student sees the admin's reason, never the college's report or who reported them. */
    @Test
    void r21_theStudentSeesOnlyTheAdminsReason() throws Exception {
        StudentReport report = reportService.file(eitAccount.getId(), reportForm(pastApproved.getId()));
        mvc.perform(post("/admin/students/{id}/block", priya.getId()).with(user(new AppUserDetails(admin))).with(csrf())
                        .param("reason", "Please follow lab safety rules.").param("reportId", report.getId().toString()))
                .andExpect(redirectedUrl("/admin/reports/" + report.getId()))
                .andExpect(flash().attribute("message", containsString("Student blocked")));

        AppUserDetails student = new AppUserDetails(priya);
        mvc.perform(get("/student").with(user(student)))
                .andExpect(content().string(containsString("t book labs right now.")))
                .andExpect(content().string(containsString("Please follow lab safety rules.")))
                .andExpect(content().string(not(containsString("soldering"))))
                .andExpect(content().string(not(containsString("Misbehaviour"))));
        mvc.perform(get("/labs/{id}/slots", futureSlot.getLab().getId()).with(user(student)))
                .andExpect(content().string(containsString(">Blocked</button>")))
                .andExpect(content().string(not(containsString(">Book</button>"))));
    }

    @Test
    void collegeReportFlowThroughThePages() throws Exception {
        AppUserDetails eit = new AppUserDetails(eitAccount);
        mvc.perform(get("/college/bookings").param("status", "APPROVED").with(user(eit)))
                .andExpect(content().string(containsString("Report student")));
        mvc.perform(get("/college/reports/new").param("bookingId", pastApproved.getId().toString()).with(user(eit)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("The student never sees your report")));

        mvc.perform(post("/college/reports").with(user(eit)).with(csrf())
                        .param("bookingId", pastApproved.getId().toString()).param("category", "NO_SHOW"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "description"));

        mvc.perform(post("/college/reports").with(user(eit)).with(csrf())
                        .param("bookingId", pastApproved.getId().toString()).param("category", "NO_SHOW")
                        .param("description", "Booked but never came."))
                .andExpect(redirectedUrl("/college/reports"));

        mvc.perform(get("/college/reports").with(user(eit)))
                .andExpect(content().string(containsString("Didn&#39;t show up")));
        mvc.perform(get("/college/bookings").param("status", "APPROVED").with(user(eit)))
                .andExpect(content().string(containsString(">Reported</span>")));
    }

    @Test
    void adminReviewsReportsWithTheStudentsRecord() throws Exception {
        StudentReport report = reportService.file(eitAccount.getId(), reportForm(pastApproved.getId()));
        AppUserDetails a = new AppUserDetails(admin);

        mvc.perform(get("/admin/reports").with(user(a)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Priya Sharma")))
                .andExpect(content().string(containsString("title=\"1 reports to review\"")));
        mvc.perform(get("/admin/reports/{id}", report.getId()).with(user(a)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("soldering")))
                .andExpect(content().string(containsString("Block this student")));

        mvc.perform(post("/admin/reports/{id}/dismiss", report.getId()).with(user(a)).with(csrf()).param("note", "Warned"))
                .andExpect(redirectedUrl("/admin/reports"));
        mvc.perform(post("/admin/students/{id}/block", priya.getId()).with(user(a)).with(csrf()).param("reason", ""))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "reason"));
    }

    @Test
    void eachRoleStaysOutOfTheOthersReportPages() throws Exception {
        mvc.perform(get("/admin/reports").with(user(new AppUserDetails(eitAccount)))).andExpect(status().isForbidden());
        mvc.perform(post("/admin/students/{id}/block", priya.getId()).with(user(new AppUserDetails(eitAccount))).with(csrf())
                .param("reason", "x")).andExpect(status().isForbidden());
        mvc.perform(get("/college/reports").with(user(new AppUserDetails(priya)))).andExpect(status().isForbidden());
        assertThat(blockService.activeBlockFor(priya.getId())).isEmpty();
    }
}
