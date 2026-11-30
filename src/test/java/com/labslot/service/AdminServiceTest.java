package com.labslot.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.labslot.FixedClockConfig;
import com.labslot.domain.AppUser;
import com.labslot.domain.Booking;
import com.labslot.domain.BookingStatus;
import com.labslot.domain.College;
import com.labslot.domain.Lab;
import com.labslot.domain.Slot;
import com.labslot.dto.CollegeForm;
import com.labslot.dto.LabForm;
import com.labslot.dto.SlotForm;
import com.labslot.dto.view.AdminBookingView;
import com.labslot.exception.BookingRuleException;
import com.labslot.exception.FieldRuleException;
import com.labslot.exception.NotFoundException;
import com.labslot.repository.AppUserRepository;
import com.labslot.repository.BookingRepository;
import com.labslot.repository.CollegeRepository;
import com.labslot.repository.LabRepository;
import com.labslot.repository.SlotRepository;

/** Decisions by the lab's college (R14), plus the admin adding colleges, labs and slots. "Now" is 1 Jan 2030, 09:00. */
@SpringBootTest
@ActiveProfiles("test")
@Import(FixedClockConfig.class)
@Transactional
class AdminServiceTest {

    private static final LocalDate LATER = LocalDate.of(2030, 1, 10);

    @Autowired private BookingService bookingService;
    @Autowired private AdminCatalogService adminCatalog;
    @Autowired private CollegeRepository colleges;
    @Autowired private LabRepository labs;
    @Autowired private SlotRepository slots;
    @Autowired private AppUserRepository users;
    @Autowired private BookingRepository bookings;

    private College eit;
    private Lab eitPhysics;
    private Slot slot;
    private AppUser priya;
    private AppUser admin;
    private AppUser eitAccount;

    @BeforeEach
    void setUp() {
        List<College> all = colleges.findAllByOrderByNameAsc();
        eit = all.get(1);
        eitPhysics = labs.save(new Lab(eit, "Physics Lab", 30));
        slot = slots.save(new Slot(eitPhysics, LATER, LocalTime.of(10, 0), LocalTime.of(12, 0), 5));
        priya = users.save(AppUser.student("Priya", "priya@cmr.edu", "{bcrypt}x", all.get(0)));
        admin = users.save(AppUser.admin("Admin", "admin@labslot.local", "{bcrypt}x"));
        eitAccount = users.save(AppUser.collegeAccount("Lab Coordinator", "labs@eit.local", "{bcrypt}x", eit));
    }

    private int seatsLeft(Slot s) {
        return slots.findById(s.getId()).orElseThrow().getAvailableSeats();
    }

    private BookingStatus statusOf(Booking b) {
        return bookings.findById(b.getId()).orElseThrow().getStatus();
    }

    // ---- approve and reject ----

    @Test
    void approvingKeepsTheSeatAndRecordsWhoDecided() {
        Booking booking = bookingService.book(priya.getId(), slot.getId());

        bookingService.approve(eitAccount.getId(), booking.getId());

        Booking saved = bookings.findById(booking.getId()).orElseThrow();
        assertThat(saved.getStatus()).isEqualTo(BookingStatus.APPROVED);
        assertThat(saved.getDecidedBy().getId()).isEqualTo(eitAccount.getId());
        assertThat(saved.getDecidedAt()).isEqualTo(FixedClockConfig.NOW);
        assertThat(seatsLeft(slot)).isEqualTo(4);
    }

    @Test
    void rejectingGivesTheSeatBack() {
        Booking booking = bookingService.book(priya.getId(), slot.getId());

        bookingService.reject(eitAccount.getId(), booking.getId());

        assertThat(statusOf(booking)).isEqualTo(BookingStatus.REJECTED);
        assertThat(seatsLeft(slot)).isEqualTo(5);
    }

    /** Bug B1 end to end: once rejected, neither the admin nor the student can return the seat again. */
    @Test
    void aRejectedRequestCanNotReturnItsSeatTwice() {
        Booking booking = bookingService.book(priya.getId(), slot.getId());
        bookingService.reject(eitAccount.getId(), booking.getId());

        assertThatThrownBy(() -> bookingService.reject(eitAccount.getId(), booking.getId()))
                .isInstanceOf(BookingRuleException.class);
        assertThatThrownBy(() -> bookingService.cancel(priya.getId(), booking.getId()))
                .isInstanceOf(BookingRuleException.class);
        assertThat(seatsLeft(slot)).isEqualTo(5);
    }

    /** R13, R14: another college and the main admin can't decide, and it looks as if the request doesn't exist. */
    @Test
    void onlyTheLabsOwnCollegeCanDecide() {
        Booking booking = bookingService.book(priya.getId(), slot.getId());
        AppUser cmrAccount = users.save(AppUser.collegeAccount("CMR Coordinator", "labs@cmr.local", "{bcrypt}x",
                colleges.findAllByOrderByNameAsc().get(0)));

        assertThatThrownBy(() -> bookingService.approve(cmrAccount.getId(), booking.getId()))
                .isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> bookingService.reject(admin.getId(), booking.getId()))
                .isInstanceOf(NotFoundException.class);
        assertThat(statusOf(booking)).isEqualTo(BookingStatus.PENDING);
        assertThat(seatsLeft(slot)).isEqualTo(4);
    }

    @Test
    void aSuspendedCollegeCannotDecide() {
        Booking booking = bookingService.book(priya.getId(), slot.getId());
        eit.suspend();

        assertThatThrownBy(() -> bookingService.approve(eitAccount.getId(), booking.getId()))
                .isInstanceOf(com.labslot.exception.CollegeInactiveException.class);
    }

    @Test
    void r10_cannotApproveOnceTheSlotHasStarted() {
        Slot today = slots.save(new Slot(eitPhysics, LocalDate.of(2030, 1, 1), LocalTime.of(8, 0), LocalTime.of(10, 0), 5));
        Booking booking = Booking.pending(priya, today, FixedClockConfig.NOW.minusDays(1));
        bookings.save(booking);

        assertThatThrownBy(() -> bookingService.approve(eitAccount.getId(), booking.getId()))
                .isInstanceOf(BookingRuleException.class)
                .hasMessageContaining("already started");
        assertThat(statusOf(booking)).isEqualTo(BookingStatus.PENDING);
    }

    @Test
    void requestListFiltersByStatusAndCountsEachStatus() {
        Slot second = slots.save(new Slot(eitPhysics, LATER, LocalTime.of(14, 0), LocalTime.of(16, 0), 5));
        Booking pending = bookingService.book(priya.getId(), slot.getId());
        Booking approved = bookingService.book(priya.getId(), second.getId());
        bookingService.approve(eitAccount.getId(), approved.getId());

        List<AdminBookingView> pendingRows = bookingService.requests(BookingStatus.PENDING);
        assertThat(pendingRows).extracting(AdminBookingView::id).containsExactly(pending.getId());
        assertThat(pendingRows.get(0).studentCollege()).isEqualTo("CMR Engineering College");
        assertThat(pendingRows.get(0).isApprovable()).isTrue();

        assertThat(bookingService.requests(null)).hasSize(2);
        assertThat(bookingService.requestCounts())
                .containsEntry(BookingStatus.PENDING, 1L)
                .containsEntry(BookingStatus.APPROVED, 1L)
                .containsEntry(BookingStatus.REJECTED, 0L);
    }

    // ---- colleges, labs, slots ----

    private SlotForm slotForm(LocalDate date, String start, String end, int seats) {
        SlotForm form = new SlotForm();
        form.setLabId(eitPhysics.getId());
        form.setDate(date);
        form.setStartTime(LocalTime.parse(start));
        form.setEndTime(LocalTime.parse(end));
        form.setSeats(seats);
        return form;
    }

    @Test
    void addsAValidSlotWithEverySeatFree() {
        Slot created = adminCatalog.createSlot(slotForm(LATER, "14:00", "16:00", 30));

        assertThat(created.getAvailableSeats()).isEqualTo(30);
        assertThat(created.getLab().getId()).isEqualTo(eitPhysics.getId());
    }

    @Test
    void r7_slotSeatsCanNotExceedTheLab() {
        assertThatThrownBy(() -> adminCatalog.createSlot(slotForm(LATER, "14:00", "16:00", 31)))
                .isInstanceOf(FieldRuleException.class)
                .hasMessage("Physics Lab has only 30 seats.")
                .extracting("field").isEqualTo("seats");
    }

    @Test
    void slotsCanNotStartInThePast() {
        assertThatThrownBy(() -> adminCatalog.createSlot(slotForm(LocalDate.of(2030, 1, 1), "08:00", "10:00", 10)))
                .isInstanceOf(FieldRuleException.class)
                .extracting("field").isEqualTo("date");
    }

    @Test
    void r11_slotsInOneLabCanNotOverlap() {
        assertThatThrownBy(() -> adminCatalog.createSlot(slotForm(LATER, "11:00", "13:00", 10)))
                .isInstanceOf(FieldRuleException.class)
                .extracting("field").isEqualTo("startTime");

        // Back-to-back is fine: 12:00 is exactly when the 10:00–12:00 slot ends.
        assertThat(adminCatalog.createSlot(slotForm(LATER, "12:00", "13:00", 10)).getId()).isNotNull();
    }

    @Test
    void labNamesAreUniqueWithinACollege() {
        LabForm form = new LabForm();
        form.setCollegeId(eit.getId());
        form.setName("  physics lab ");
        form.setCapacity(20);

        assertThatThrownBy(() -> adminCatalog.createLab(form))
                .isInstanceOf(FieldRuleException.class)
                .extracting("field").isEqualTo("name");
    }

    @Test
    void collegeNamesAreUnique() {
        CollegeForm form = new CollegeForm();
        form.setName("cmr engineering college");
        form.setLocation("Hyderabad");

        assertThatThrownBy(() -> adminCatalog.createCollege(form))
                .isInstanceOf(FieldRuleException.class)
                .extracting("field").isEqualTo("name");

        form.setName("Vardhaman College");
        assertThat(adminCatalog.createCollege(form).getId()).isNotNull();
        assertThat(adminCatalog.colleges()).hasSize(3);
    }

    @Test
    void labListGroupsLabsUnderTheirCollege() {
        assertThat(adminCatalog.labsByCollege())
                .anySatisfy(g -> {
                    assertThat(g.collegeName()).isEqualTo("Example Institute of Technology");
                    assertThat(g.labs()).singleElement().satisfies(lab -> {
                        assertThat(lab.name()).isEqualTo("Physics Lab");
                        assertThat(lab.upcomingSlots()).isEqualTo(1);
                    });
                });
    }
}
