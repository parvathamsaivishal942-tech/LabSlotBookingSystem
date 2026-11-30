package com.labslot.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.labslot.domain.AppUser;
import com.labslot.domain.Booking;
import com.labslot.domain.BookingStatus;
import com.labslot.domain.StudentBlock;
import com.labslot.domain.StudentReport;
import com.labslot.dto.BlockForm;
import com.labslot.dto.view.BlockView;
import com.labslot.dto.view.BookingView;
import com.labslot.dto.view.ReportView;
import com.labslot.dto.view.StudentRecordView;
import com.labslot.exception.FieldRuleException;
import com.labslot.exception.NotFoundException;
import com.labslot.exception.RuleException;
import com.labslot.repository.AppUserRepository;
import com.labslot.repository.BookingRepository;
import com.labslot.repository.SlotRepository;
import com.labslot.repository.StudentBlockRepository;
import com.labslot.repository.StudentReportRepository;

/** The main admin blocks and unblocks students (D-28 to D-31, R18 to R21). */
@Service
public class StudentBlockService {

    static final String BLOCK_CANCEL_REASON = "Your account was blocked by the main admin.";
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);

    private final StudentBlockRepository blocks;
    private final StudentReportRepository reports;
    private final BookingRepository bookings;
    private final SlotRepository slots;
    private final AppUserRepository users;
    private final Clock clock;

    public StudentBlockService(StudentBlockRepository blocks, StudentReportRepository reports,
            BookingRepository bookings, SlotRepository slots, AppUserRepository users, Clock clock) {
        this.blocks = blocks;
        this.reports = reports;
        this.bookings = bookings;
        this.slots = slots;
        this.users = users;
        this.clock = clock;
    }

    /** The message a blocked student sees when they try to book (R21: only the admin's reason and the end). */
    static String blockedMessage(StudentBlock block) {
        String until = block.getEndsAt() == null
                ? "until the main admin lifts it"
                : "until the end of " + DAY.format(block.getEndsAt().toLocalDate().minusDays(1));
        return "You can't book labs right now. Your account is blocked " + until + ". Reason: " + block.getReason();
    }

    /**
     * Block a student (R18). Cancels their upcoming PENDING and APPROVED bookings with a reason and returns
     * the seats (R19, D-29). If reportId is given, that report is marked "action taken".
     * Lock order D-32: the student, then their bookings' slots (lowest id first), then the bookings.
     *
     * @return how many bookings were cancelled
     */
    @Transactional
    public int block(Long adminId, Long studentId, BlockForm form) {
        AppUser admin = users.findById(adminId).filter(AppUser::isAdmin)
                .orElseThrow(() -> new NotFoundException("We couldn't find your account."));
        AppUser student = users.findByIdForUpdate(studentId).filter(AppUser::isStudent)
                .orElseThrow(() -> new NotFoundException("We couldn't find that student."));
        LocalDateTime now = LocalDateTime.now(clock);

        if (!blocks.findActive(studentId, now).isEmpty()) {
            throw new RuleException(student.getName() + " is already blocked. Unblock them first to change the block.");
        }
        LocalDateTime endsAt = null;
        if (form.getLastDay() != null) {
            if (form.getLastDay().isBefore(now.toLocalDate())) {
                throw new FieldRuleException("lastDay", "Choose today or a later date, or leave it empty.");
            }
            endsAt = form.getLastDay().plusDays(1).atStartOfDay();
        }
        StudentReport report = null;
        if (form.getReportId() != null) {
            report = reports.findById(form.getReportId())
                    .filter(r -> r.getStudent().getId().equals(studentId))
                    .orElseThrow(() -> new NotFoundException("We couldn't find that report."));
        }

        List<Long> slotIds = bookings.findSlotIdsByStudentIdAndStatusIn(studentId, BookingStatus.ACTIVE);
        if (!slotIds.isEmpty()) {
            slots.findAllByIdForUpdate(slotIds);
        }
        int cancelled = 0;
        for (Booking booking : bookings.findByStudentIdAndStatusInForUpdate(studentId, BookingStatus.ACTIVE)) {
            if (!booking.getSlot().hasStartedAt(now)) {
                booking.cancelWithReason(BLOCK_CANCEL_REASON);
                cancelled++;
            }
        }

        blocks.save(StudentBlock.create(student, form.getReason(), now, endsAt, admin, report));
        if (report != null) {
            report.markActionTaken(admin, "Student blocked.", now);
        }
        return cancelled;
    }

    /** Lift every active block on the student. Bookings cancelled by the block stay cancelled. */
    @Transactional
    public void unblock(Long adminId, Long studentId) {
        AppUser admin = users.findById(adminId).filter(AppUser::isAdmin)
                .orElseThrow(() -> new NotFoundException("We couldn't find your account."));
        users.findByIdForUpdate(studentId).filter(AppUser::isStudent)
                .orElseThrow(() -> new NotFoundException("We couldn't find that student."));
        LocalDateTime now = LocalDateTime.now(clock);
        List<StudentBlock> active = blocks.findActive(studentId, now);
        if (active.isEmpty()) {
            throw new RuleException("This student isn't blocked.");
        }
        active.forEach(b -> b.lift(admin, now));
    }

    /** The block the student sees a notice about, if any (R21: the view shows only reason and end). */
    @Transactional(readOnly = true)
    public Optional<BlockView> activeBlockFor(Long studentId) {
        LocalDateTime now = LocalDateTime.now(clock);
        return blocks.findActive(studentId, now).stream().findFirst().map(b -> BlockView.of(b, now));
    }

    /** The main admin's full view of one student, across every college (D-28). */
    @Transactional(readOnly = true)
    public StudentRecordView record(Long studentId) {
        AppUser student = users.findById(studentId).filter(AppUser::isStudent)
                .orElseThrow(() -> new NotFoundException("We couldn't find that student."));
        LocalDateTime now = LocalDateTime.now(clock);
        List<BookingView> bookingViews = bookings.findByStudentIdOrderByCreatedAtDesc(studentId).stream()
                .map(b -> BookingView.of(b, now)).toList();
        List<ReportView> reportViews = reports.findByStudentIdOrderByCreatedAtDesc(studentId).stream()
                .map(ReportView::of).toList();
        List<BlockView> blockViews = blocks.findByStudentIdOrderByStartsAtDesc(studentId).stream()
                .map(b -> BlockView.of(b, now)).toList();
        BlockView active = blockViews.stream().filter(BlockView::active).findFirst().orElse(null);
        return new StudentRecordView(student.getId(), student.getName(), student.getEmail(),
                student.getHomeCollege().getName(), bookingViews, reportViews, blockViews, active);
    }
}
