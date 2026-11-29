package com.labslot.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import com.labslot.domain.AppUser;
import com.labslot.domain.Booking;
import com.labslot.domain.BookingStatus;
import com.labslot.domain.College;
import com.labslot.domain.CollegeStatus;
import com.labslot.domain.Lab;
import com.labslot.domain.Slot;

/**
 * Runs the real Flyway migrations on H2, then checks that Hibernate's view of the tables matches
 * (ddl-auto=validate) and that the custom queries return the right rows.
 */
@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class RepositoryTest {

    private static final LocalDate DAY = LocalDate.of(2030, 1, 10);
    private static final LocalDateTime NOW = LocalDateTime.of(2030, 1, 1, 9, 0);

    @Autowired private TestEntityManager em;
    @Autowired private CollegeRepository colleges;
    @Autowired private AppUserRepository users;
    @Autowired private SlotRepository slots;
    @Autowired private BookingRepository bookings;

    private College cmr;
    private College eit;
    private Lab physics;

    @BeforeEach
    void setUp() {
        List<College> all = colleges.findAllByOrderByNameAsc();
        cmr = all.get(0);
        eit = all.get(1);
        physics = em.persist(new Lab(eit, "Physics Lab", 30));
    }

    @Test
    void flywaySeedsTheTwoOriginalColleges() {
        assertThat(colleges.findAllByOrderByNameAsc())
                .extracting(College::getName)
                .containsExactly("CMR Engineering College", "Example Institute of Technology");
    }

    @Test
    void studentsSeeEveryCollegeExceptTheirOwn() {
        assertThat(colleges.findByStatusAndIdNotOrderByNameAsc(CollegeStatus.ACTIVE, cmr.getId()))
                .extracting(College::getName)
                .containsExactly("Example Institute of Technology");
    }

    @Test
    void upcomingSlotsAreInDateAndTimeOrderAndSkipEarlierDays() {
        em.persist(new Slot(physics, DAY.minusDays(1), LocalTime.of(10, 0), LocalTime.of(12, 0), 10));
        Slot afternoon = em.persist(new Slot(physics, DAY, LocalTime.of(14, 0), LocalTime.of(16, 0), 10));
        Slot morning = em.persist(new Slot(physics, DAY, LocalTime.of(9, 0), LocalTime.of(11, 0), 10));
        Slot nextDay = em.persist(new Slot(physics, DAY.plusDays(1), LocalTime.of(8, 0), LocalTime.of(9, 0), 10));

        assertThat(slots.findUpcoming(physics.getId(), DAY)).containsExactly(morning, afternoon, nextDay);
    }

    @Test
    void lockedLoadReturnsTheSlotWithItsCollege() {
        Slot slot = em.persistFlushFind(new Slot(physics, DAY, LocalTime.of(10, 0), LocalTime.of(12, 0), 10));
        em.clear();

        Slot locked = slots.findByIdForUpdate(slot.getId()).orElseThrow();

        assertThat(locked.isAtCollege(eit)).isTrue();
        assertThat(locked.getLab().getCollege().getName()).isEqualTo("Example Institute of Technology");
    }

    @Test
    void activeBookingCheckIgnoresCancelledBookings() {
        AppUser priya = users.save(AppUser.student("Priya", "priya@cmr.edu", "{bcrypt}hash", cmr));
        Slot slot = em.persist(new Slot(physics, DAY, LocalTime.of(10, 0), LocalTime.of(12, 0), 10));
        Booking booking = bookings.save(Booking.pending(priya, slot, NOW));
        em.flush();

        assertThat(bookings.existsByStudentIdAndSlotIdAndStatusIn(priya.getId(), slot.getId(), BookingStatus.ACTIVE))
                .isTrue();

        booking.cancelByStudent(NOW);
        em.flush();

        assertThat(bookings.existsByStudentIdAndSlotIdAndStatusIn(priya.getId(), slot.getId(), BookingStatus.ACTIVE))
                .isFalse();
    }

    @Test
    void studentsCanOnlyLoadTheirOwnBooking() {
        AppUser priya = users.save(AppUser.student("Priya", "priya@cmr.edu", "{bcrypt}hash", cmr));
        AppUser ravi = users.save(AppUser.student("Ravi", "ravi@cmr.edu", "{bcrypt}hash", cmr));
        Slot slot = em.persist(new Slot(physics, DAY, LocalTime.of(10, 0), LocalTime.of(12, 0), 10));
        Booking booking = bookings.save(Booking.pending(priya, slot, NOW));
        em.flush();

        assertThat(bookings.findByIdAndStudentId(booking.getId(), priya.getId())).isPresent();
        assertThat(bookings.findByIdAndStudentId(booking.getId(), ravi.getId())).isEmpty();
    }

    @Test
    void emailsAreStoredInLowerCaseAndMustBeUnique() {
        users.saveAndFlush(AppUser.student("Priya", "  Priya@CMR.edu ", "{bcrypt}hash", cmr));

        assertThat(users.findByEmail("priya@cmr.edu")).isPresent();
        assertThatThrownBy(() -> users.saveAndFlush(AppUser.student("Copy", "PRIYA@cmr.edu", "{bcrypt}hash", cmr)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
