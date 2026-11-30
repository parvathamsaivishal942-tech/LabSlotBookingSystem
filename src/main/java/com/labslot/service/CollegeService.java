package com.labslot.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.labslot.domain.AppUser;
import com.labslot.domain.BookingStatus;
import com.labslot.domain.College;
import com.labslot.domain.Lab;
import com.labslot.domain.Slot;
import com.labslot.dto.CollegeLabForm;
import com.labslot.dto.LabForm;
import com.labslot.dto.SlotForm;
import com.labslot.dto.view.AdminLabView;
import com.labslot.dto.view.CollegeDashboardView;
import com.labslot.dto.view.LabView;
import com.labslot.exception.CollegeInactiveException;
import com.labslot.exception.FieldRuleException;
import com.labslot.exception.NotFoundException;
import com.labslot.repository.AppUserRepository;
import com.labslot.repository.BookingRepository;
import com.labslot.repository.LabRepository;
import com.labslot.repository.SlotRepository;

/**
 * Pages for COLLEGE accounts (D-23). Every method works only on the logged-in account's own college (R13),
 * and only while that college is ACTIVE (R12).
 */
@Service
@Transactional(readOnly = true)
public class CollegeService {

    private final AppUserRepository users;
    private final LabRepository labs;
    private final SlotRepository slots;
    private final BookingRepository bookings;
    private final AdminCatalogService catalog;
    private final Clock clock;

    public CollegeService(AppUserRepository users, LabRepository labs, SlotRepository slots,
            BookingRepository bookings, AdminCatalogService catalog, Clock clock) {
        this.users = users;
        this.labs = labs;
        this.slots = slots;
        this.bookings = bookings;
        this.catalog = catalog;
        this.clock = clock;
    }

    /** The account's college, if the account is a college account and its college is ACTIVE. */
    public College collegeOf(Long accountId) {
        AppUser account = users.findById(accountId)
                .filter(AppUser::isCollege)
                .orElseThrow(() -> new NotFoundException("We couldn't find your college account."));
        return activeCollegeOf(account);
    }

    public CollegeDashboardView dashboard(Long accountId) {
        AppUser account = users.findById(accountId)
                .filter(AppUser::isCollege)
                .orElseThrow(() -> new NotFoundException("We couldn't find your college account."));
        College college = activeCollegeOf(account);
        return new CollegeDashboardView(college.getName(), college.getLocation(), account.getName(),
                labs.countByCollegeId(college.getId()),
                slots.countByLabCollegeIdAndDateGreaterThanEqual(college.getId(), LocalDate.now(clock)),
                bookings.countBySlotLabCollegeIdAndStatus(college.getId(), BookingStatus.PENDING));
    }

    /** For the badge next to "Requests" in a college's navbar. */
    public long pendingRequestCount(Long collegeId) {
        return bookings.countBySlotLabCollegeIdAndStatus(collegeId, BookingStatus.PENDING);
    }

    /** The college's own labs, A–Z, with their upcoming slots. */
    public List<AdminLabView.LabRow> myLabs(Long accountId) {
        College college = collegeOf(accountId);
        LocalDate today = LocalDate.now(clock);
        return labs.findByCollegeIdOrderByNameAsc(college.getId()).stream()
                .map(lab -> new AdminLabView.LabRow(lab.getId(), lab.getName(), lab.getCapacity(),
                        slots.countByLabIdAndDateGreaterThanEqual(lab.getId(), today)))
                .toList();
    }

    /** The college's own labs for the "Add a slot" dropdown. */
    public List<LabView> myLabsForSlotForm(Long accountId) {
        College college = collegeOf(accountId);
        return labs.findByCollegeIdOrderByNameAsc(college.getId()).stream()
                .map(lab -> new LabView(lab.getId(), lab.getName(), lab.getCapacity(),
                        college.getId(), college.getName(), college.getLocation()))
                .toList();
    }

    /** Adds a lab to the account's own college. It goes live immediately (D-26). */
    @Transactional
    public Lab createLab(Long accountId, CollegeLabForm form) {
        College college = collegeOf(accountId);
        LabForm labForm = new LabForm();
        labForm.setCollegeId(college.getId());
        labForm.setName(form.getName());
        labForm.setCapacity(form.getCapacity());
        return catalog.createLab(labForm);
    }

    /** Adds a slot to one of the account's own labs (R13), with the usual slot rules (R7, R8, R11). */
    @Transactional
    public Slot createSlot(Long accountId, SlotForm form) {
        College college = collegeOf(accountId);
        boolean ownLab = labs.findWithCollegeById(form.getLabId())
                .map(lab -> lab.getCollege().getId().equals(college.getId()))
                .orElse(false);
        if (!ownLab) {
            throw new FieldRuleException("labId", "Choose one of your college's labs.");
        }
        return catalog.createSlot(form);
    }

    /**
     * Login already refuses inactive colleges, but a college can be suspended while someone is logged in.
     * Checking again on every college action stops that session from doing anything (R12).
     */
    static College activeCollegeOf(AppUser account) {
        College college = account.getHomeCollege();
        if (!college.isActive()) {
            throw new CollegeInactiveException(college.getName());
        }
        return college;
    }
}
