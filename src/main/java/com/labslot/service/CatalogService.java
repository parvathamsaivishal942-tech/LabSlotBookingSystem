package com.labslot.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.labslot.domain.AppUser;
import com.labslot.domain.BookingStatus;
import com.labslot.domain.College;
import com.labslot.domain.CollegeStatus;
import com.labslot.domain.Lab;
import com.labslot.domain.LabStatus;
import com.labslot.dto.view.CollegeLabsView;
import com.labslot.dto.view.CollegeView;
import com.labslot.dto.view.LabSlotsView;
import com.labslot.dto.view.LabView;
import com.labslot.dto.view.SlotView;
import com.labslot.exception.BookingRuleException;
import com.labslot.exception.NotFoundException;
import com.labslot.repository.AppUserRepository;
import com.labslot.repository.BookingRepository;
import com.labslot.repository.CollegeRepository;
import com.labslot.repository.LabRepository;
import com.labslot.repository.SlotRepository;

/**
 * Read-only browsing for students: colleges, labs and slots.
 * Rule R1 applies here too: a student's own college is never shown, even by typing its URL.
 */
@Service
@Transactional(readOnly = true)
public class CatalogService {

    static final String OWN_COLLEGE_MESSAGE = "That's your own college. You can only book labs at other colleges.";

    private final AppUserRepository users;
    private final CollegeRepository colleges;
    private final LabRepository labs;
    private final SlotRepository slots;
    private final BookingRepository bookings;
    private final Clock clock;

    public CatalogService(AppUserRepository users, CollegeRepository colleges, LabRepository labs,
            SlotRepository slots, BookingRepository bookings, Clock clock) {
        this.users = users;
        this.colleges = colleges;
        this.labs = labs;
        this.slots = slots;
        this.bookings = bookings;
        this.clock = clock;
    }

    /** Every ACTIVE college except the student's own, with how many labs each has (R1, R12). */
    public List<CollegeView> collegesFor(Long studentId) {
        Long homeCollegeId = homeCollegeId(studentId);
        return colleges.findByStatusAndIdNotOrderByNameAsc(CollegeStatus.ACTIVE, homeCollegeId).stream()
                .map(c -> CollegeView.of(c, labs.countByCollegeIdAndStatus(c.getId(), LabStatus.ACTIVE)))
                .toList();
    }

    public CollegeLabsView labsAt(Long collegeId, Long studentId) {
        // A college that isn't ACTIVE looks the same as one that doesn't exist (R12).
        College college = colleges.findById(collegeId)
                .filter(College::isActive)
                .orElseThrow(() -> new NotFoundException("We couldn't find that college."));
        refuseOwnCollege(college.getId(), studentId);

        List<Lab> collegeLabs = labs.findByCollegeIdAndStatusOrderByNameAsc(collegeId, LabStatus.ACTIVE);
        List<LabView> labViews = collegeLabs.stream()
                .map(lab -> new LabView(lab.getId(), lab.getName(), lab.getCapacity(),
                        college.getId(), college.getName(), college.getLocation()))
                .toList();
        return new CollegeLabsView(CollegeView.of(college, collegeLabs.size()), labViews);
    }

    /** Slots that haven't started yet, earliest first, marking the ones this student already requested. */
    public LabSlotsView slotsFor(Long labId, Long studentId) {
        Lab lab = labs.findWithCollegeById(labId)
                .filter(l -> l.isActive() && l.getCollege().isActive())
                .orElseThrow(() -> new NotFoundException("We couldn't find that lab."));
        refuseOwnCollege(lab.getCollege().getId(), studentId);

        LocalDateTime now = LocalDateTime.now(clock);
        Set<Long> requested = bookings.findSlotIdsWithStatus(studentId, labId, BookingStatus.ACTIVE);
        List<SlotView> slotViews = slots.findUpcoming(labId, LocalDate.from(now)).stream()
                .filter(slot -> !slot.hasStartedAt(now))
                .map(slot -> SlotView.of(slot, requested.contains(slot.getId())))
                .toList();
        return new LabSlotsView(LabView.of(lab), slotViews);
    }

    private void refuseOwnCollege(Long collegeId, Long studentId) {
        if (collegeId.equals(homeCollegeId(studentId))) {
            throw new BookingRuleException(OWN_COLLEGE_MESSAGE);
        }
    }

    private Long homeCollegeId(Long studentId) {
        AppUser student = users.findById(studentId)
                .orElseThrow(() -> new NotFoundException("We couldn't find your account."));
        return student.getHomeCollege().getId();
    }
}
