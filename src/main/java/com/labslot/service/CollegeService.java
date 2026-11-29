package com.labslot.service;

import java.time.Clock;
import java.time.LocalDate;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.labslot.domain.AppUser;
import com.labslot.domain.BookingStatus;
import com.labslot.domain.College;
import com.labslot.dto.view.CollegeDashboardView;
import com.labslot.exception.NotFoundException;
import com.labslot.exception.RuleException;
import com.labslot.repository.AppUserRepository;
import com.labslot.repository.BookingRepository;
import com.labslot.repository.LabRepository;
import com.labslot.repository.SlotRepository;

/**
 * Pages for COLLEGE accounts (D-23). Every method works only on the logged-in account's own college (R13).
 * Phase 10 adds labs, slots and booking approvals here.
 */
@Service
@Transactional(readOnly = true)
public class CollegeService {

    private final AppUserRepository users;
    private final LabRepository labs;
    private final SlotRepository slots;
    private final BookingRepository bookings;
    private final Clock clock;

    public CollegeService(AppUserRepository users, LabRepository labs, SlotRepository slots,
            BookingRepository bookings, Clock clock) {
        this.users = users;
        this.labs = labs;
        this.slots = slots;
        this.bookings = bookings;
        this.clock = clock;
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

    /**
     * Login already refuses inactive colleges, but a college can be suspended while someone is logged in.
     * Checking again here stops that session from doing anything (R12).
     */
    static College activeCollegeOf(AppUser account) {
        College college = account.getHomeCollege();
        if (!college.isActive()) {
            throw new RuleException(college.getName() + " isn't active right now, so its pages are closed. "
                    + "Contact the main admin.");
        }
        return college;
    }
}
