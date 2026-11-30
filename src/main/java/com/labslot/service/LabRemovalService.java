package com.labslot.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.labslot.domain.AppUser;
import com.labslot.domain.Booking;
import com.labslot.domain.BookingStatus;
import com.labslot.domain.College;
import com.labslot.domain.Lab;
import com.labslot.domain.Slot;
import com.labslot.exception.NotFoundException;
import com.labslot.repository.AppUserRepository;
import com.labslot.repository.BookingRepository;
import com.labslot.repository.LabRepository;
import com.labslot.repository.SlotRepository;

/**
 * Removing a lab (D-27). The main admin can remove any lab; a college only its own (R13).
 * <ul>
 *   <li>A lab that never had a booking is deleted outright, with its slots (R16).</li>
 *   <li>Otherwise it's archived: hidden from students, its upcoming PENDING and APPROVED bookings are
 *       cancelled with a reason the student sees, and their seats return (R15). Past bookings stay.</li>
 * </ul>
 */
@Service
public class LabRemovalService {

    /** What happened, for the confirmation message. */
    public record Result(String labName, boolean deleted, int cancelledBookings) {

        public String message() {
            if (deleted) {
                return labName + " had no bookings, so it was deleted.";
            }
            if (cancelledBookings == 0) {
                return labName + " was removed. It had no upcoming bookings to cancel.";
            }
            return labName + " was removed. " + cancelledBookings
                    + (cancelledBookings == 1 ? " upcoming booking was" : " upcoming bookings were")
                    + " cancelled, and the students can see why.";
        }
    }

    private final LabRepository labs;
    private final SlotRepository slots;
    private final BookingRepository bookings;
    private final AppUserRepository users;
    private final Clock clock;

    public LabRemovalService(LabRepository labs, SlotRepository slots, BookingRepository bookings,
            AppUserRepository users, Clock clock) {
        this.labs = labs;
        this.slots = slots;
        this.bookings = bookings;
        this.users = users;
        this.clock = clock;
    }

    @Transactional
    public Result removeByAdmin(Long adminId, Long labId) {
        AppUser admin = users.findById(adminId)
                .filter(AppUser::isAdmin)
                .orElseThrow(() -> new NotFoundException("We couldn't find your account."));
        Lab lab = labs.findWithCollegeById(labId)
                .orElseThrow(() -> new NotFoundException("We couldn't find that lab."));
        return remove(lab, admin, "This lab was removed by the main admin.");
    }

    @Transactional
    public Result removeByCollege(Long collegeAccountId, Long labId) {
        AppUser account = users.findById(collegeAccountId)
                .filter(AppUser::isCollege)
                .orElseThrow(() -> new NotFoundException("We couldn't find your college account."));
        College college = CollegeService.activeCollegeOf(account);
        // Another college's lab looks as if it doesn't exist (R13).
        Lab lab = labs.findWithCollegeById(labId)
                .filter(l -> l.getCollege().getId().equals(college.getId()))
                .orElseThrow(() -> new NotFoundException("We couldn't find that lab."));
        return remove(lab, account, "This lab was removed by " + college.getName() + ".");
    }

    private Result remove(Lab lab, AppUser by, String reason) {
        String name = lab.getName();
        // Lock order D-32: every slot of the lab first, so no booking can be added or changed meanwhile.
        List<Slot> labSlots = slots.findAllByLabIdForUpdate(lab.getId());

        if (bookings.countBySlotLabId(lab.getId()) == 0) {                                     // R16
            slots.deleteAll(labSlots);
            labs.delete(lab);
            return new Result(name, true, 0);
        }

        // Then the bookings. Locking reads always see the latest committed rows.
        LocalDateTime now = LocalDateTime.now(clock);
        int cancelled = 0;
        for (Booking booking : bookings.findByLabIdAndStatusInForUpdate(lab.getId(), BookingStatus.ACTIVE)) {
            if (!booking.getSlot().hasStartedAt(now)) {                                        // R15
                booking.cancelWithReason(reason);
                cancelled++;
            }
        }
        lab.archive(by, now);
        return new Result(name, false, cancelled);
    }
}
