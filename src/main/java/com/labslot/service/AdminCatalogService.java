package com.labslot.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.labslot.domain.AppUser;
import com.labslot.domain.BookingStatus;
import com.labslot.domain.College;
import com.labslot.domain.CollegeStatus;
import com.labslot.domain.Lab;
import com.labslot.domain.LabStatus;
import com.labslot.domain.Role;
import com.labslot.domain.Slot;
import com.labslot.dto.CollegeForm;
import com.labslot.dto.LabForm;
import com.labslot.dto.SlotForm;
import com.labslot.dto.view.AdminCollegeView;
import com.labslot.dto.view.AdminLabView;
import com.labslot.dto.view.CollegeView;
import com.labslot.dto.view.LabView;
import com.labslot.exception.FieldRuleException;
import com.labslot.exception.NotFoundException;
import com.labslot.repository.AppUserRepository;
import com.labslot.repository.BookingRepository;
import com.labslot.repository.CollegeRepository;
import com.labslot.repository.LabRepository;
import com.labslot.repository.SlotRepository;

/**
 * Admins add colleges, labs and slots. Form annotations catch missing or malformed input;
 * the rules that need the database are checked here and reported against a form field.
 */
@Service
public class AdminCatalogService {

    private final CollegeRepository colleges;
    private final LabRepository labs;
    private final SlotRepository slots;
    private final AppUserRepository users;
    private final BookingRepository bookings;
    private final Clock clock;

    public AdminCatalogService(CollegeRepository colleges, LabRepository labs, SlotRepository slots,
            AppUserRepository users, BookingRepository bookings, Clock clock) {
        this.colleges = colleges;
        this.labs = labs;
        this.slots = slots;
        this.users = users;
        this.bookings = bookings;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<CollegeView> colleges() {
        return colleges.findAllByOrderByNameAsc().stream()
                .map(c -> CollegeView.of(c, labs.countByCollegeIdAndStatus(c.getId(), LabStatus.ACTIVE)))
                .toList();
    }

    /**
     * Every lab across all colleges, grouped by college (A–Z), with upcoming slots and active bookings.
     * Archived labs are included and marked, so the main admin keeps the full picture.
     */
    @Transactional(readOnly = true)
    public List<AdminLabView> labsByCollege() {
        Map<Long, AdminLabView> groups = new LinkedHashMap<>();
        for (College college : colleges.findAllByOrderByNameAsc()) {
            groups.put(college.getId(), new AdminLabView(college.getId(), college.getName(), new ArrayList<>()));
        }
        for (Lab lab : labs.findAllByOrderByCollegeNameAscNameAsc()) {
            groups.get(lab.getCollege().getId()).labs().add(labRow(lab));
        }
        return List.copyOf(groups.values());
    }

    /** One row for a lab list. Used for the main admin's list and a college's own list. */
    @Transactional(readOnly = true)
    public AdminLabView.LabRow labRow(Lab lab) {
        return new AdminLabView.LabRow(lab.getId(), lab.getName(), lab.getCapacity(),
                slots.countByLabIdAndDateGreaterThanEqual(lab.getId(), LocalDate.now(clock)),
                bookings.countBySlotLabIdAndStatusIn(lab.getId(), BookingStatus.ACTIVE),
                !lab.isActive(), lab.getArchivedAt());
    }

    /** Every lab with its college, for the "Add a slot" dropdown. */
    @Transactional(readOnly = true)
    public List<LabView> allLabs() {
        return labs.findByStatusOrderByCollegeNameAscNameAsc(LabStatus.ACTIVE).stream().map(LabView::of).toList();
    }

    /** The admin's college list, with each college's account. A null status means every status. */
    @Transactional(readOnly = true)
    public List<AdminCollegeView> collegesForAdmin(CollegeStatus status) {
        Map<Long, AppUser> accounts = new HashMap<>();
        for (AppUser account : users.findByRole(Role.COLLEGE)) {
            accounts.put(account.getHomeCollege().getId(), account);
        }
        List<College> rows = status == null
                ? colleges.findAllByOrderByNameAsc()
                : colleges.findByStatusOrderByNameAsc(status);
        return rows.stream()
                .map(c -> AdminCollegeView.of(c, labs.countByCollegeIdAndStatus(c.getId(), LabStatus.ACTIVE), accounts.get(c.getId())))
                .toList();
    }

    /** How many colleges have each status, for the filter tabs. */
    @Transactional(readOnly = true)
    public Map<CollegeStatus, Long> collegeCounts() {
        Map<CollegeStatus, Long> counts = new EnumMap<>(CollegeStatus.class);
        for (CollegeStatus s : CollegeStatus.values()) {
            counts.put(s, colleges.countByStatus(s));
        }
        return counts;
    }

    /** For the badge next to "Colleges" in the main admin's navbar. */
    @Transactional(readOnly = true)
    public long pendingCollegeCount() {
        return colleges.countByStatus(CollegeStatus.PENDING);
    }

    /** PENDING or REJECTED → ACTIVE. The college's account can log in from now on (D-25). */
    @Transactional
    public College approveCollege(Long collegeId) {
        College college = findCollege(collegeId);
        college.approve();
        return college;
    }

    /** PENDING → REJECTED. */
    @Transactional
    public College rejectCollege(Long collegeId) {
        College college = findCollege(collegeId);
        college.reject();
        return college;
    }

    /** ACTIVE → SUSPENDED. Students stop seeing it and its account can't log in (R12). */
    @Transactional
    public College suspendCollege(Long collegeId) {
        College college = findCollege(collegeId);
        college.suspend();
        return college;
    }

    /** SUSPENDED → ACTIVE. */
    @Transactional
    public College reactivateCollege(Long collegeId) {
        College college = findCollege(collegeId);
        college.reactivate();
        return college;
    }

    private College findCollege(Long collegeId) {
        return colleges.findById(collegeId)
                .orElseThrow(() -> new NotFoundException("We couldn't find that college."));
    }

    @Transactional
    public College createCollege(CollegeForm form) {
        if (colleges.existsByNameIgnoreCase(form.getName().trim())) {
            throw new FieldRuleException("name", "A college with this name already exists.");
        }
        return colleges.save(new College(form.getName(), form.getLocation()));
    }

    @Transactional
    public Lab createLab(LabForm form) {
        College college = colleges.findById(form.getCollegeId())
                .orElseThrow(() -> new FieldRuleException("collegeId", "That college doesn't exist. Choose one from the list."));
        if (labs.existsByCollegeIdAndNameIgnoreCase(college.getId(), form.getName().trim())) {
            throw new FieldRuleException("name", college.getName()
                    + " already has a lab with this name (removed labs keep their names). Choose another name.");
        }
        return labs.save(new Lab(college, form.getName(), form.getCapacity()));
    }

    /** Rules: not in the past (D-20), seats ≤ capacity (R7), no overlap in the same lab (R11). End after start (R8) is checked by the form. */
    @Transactional
    public Slot createSlot(SlotForm form) {
        Lab lab = labs.findWithCollegeById(form.getLabId())
                .filter(Lab::isActive)
                .orElseThrow(() -> new FieldRuleException("labId", "That lab doesn't exist or was removed. Choose one from the list."));

        if (!LocalDateTime.of(form.getDate(), form.getStartTime()).isAfter(LocalDateTime.now(clock))) {
            throw new FieldRuleException("date", "This date and start time are already in the past.");
        }
        if (form.getSeats() > lab.getCapacity()) {
            throw new FieldRuleException("seats", lab.getName() + " has only " + lab.getCapacity() + " seats.");
        }
        if (slots.existsOverlapping(lab.getId(), form.getDate(), form.getStartTime(), form.getEndTime())) {
            throw new FieldRuleException("startTime", lab.getName() + " already has a slot at this time on this day.");
        }
        return slots.save(new Slot(lab, form.getDate(), form.getStartTime(), form.getEndTime(), form.getSeats()));
    }
}
