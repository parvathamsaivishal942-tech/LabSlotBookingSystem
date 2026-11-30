package com.labslot.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.labslot.domain.AppUser;
import com.labslot.domain.Booking;
import com.labslot.domain.BookingStatus;
import com.labslot.domain.College;
import com.labslot.domain.ReportStatus;
import com.labslot.domain.StudentReport;
import com.labslot.dto.ReportForm;
import com.labslot.dto.view.AdminBookingView;
import com.labslot.dto.view.ReportView;
import com.labslot.exception.NotFoundException;
import com.labslot.exception.RuleException;
import com.labslot.repository.AppUserRepository;
import com.labslot.repository.BookingRepository;
import com.labslot.repository.StudentReportRepository;

/** Colleges report students; the main admin reviews reports (D-28, R17). */
@Service
public class ReportService {

    private final StudentReportRepository reports;
    private final BookingRepository bookings;
    private final AppUserRepository users;
    private final Clock clock;

    public ReportService(StudentReportRepository reports, BookingRepository bookings, AppUserRepository users,
            Clock clock) {
        this.reports = reports;
        this.bookings = bookings;
        this.users = users;
        this.clock = clock;
    }

    // ---------- colleges ----------

    /** The booking a college wants to report, if R17 allows it. Shown at the top of the report form. */
    @Transactional(readOnly = true)
    public AdminBookingView reportableBooking(Long collegeAccountId, Long bookingId) {
        Booking booking = checkReportable(collegeAccount(collegeAccountId), bookingId);
        return AdminBookingView.of(booking, LocalDateTime.now(clock));
    }

    /**
     * R17: only for an APPROVED booking at the college's own lab, once the session has started,
     * and only once per booking.
     */
    @Transactional
    public StudentReport file(Long collegeAccountId, ReportForm form) {
        AppUser account = collegeAccount(collegeAccountId);
        Booking booking = checkReportable(account, form.getBookingId());
        return reports.save(StudentReport.file(booking, account, form.getCategory(), form.getDescription(),
                LocalDateTime.now(clock)));
    }

    @Transactional(readOnly = true)
    public List<ReportView> reportsByCollege(Long collegeAccountId) {
        College college = CollegeService.activeCollegeOf(collegeAccount(collegeAccountId));
        return reports.findByCollegeIdOrderByCreatedAtDesc(college.getId()).stream().map(ReportView::of).toList();
    }

    /** Which of the college's bookings were already reported, so the requests list can say "Reported". */
    @Transactional(readOnly = true)
    public Set<Long> reportedBookingIds(Long collegeId) {
        return reports.findReportedBookingIds(collegeId);
    }

    private Booking checkReportable(AppUser account, Long bookingId) {
        College college = CollegeService.activeCollegeOf(account);
        Booking booking = bookings.findById(bookingId)
                .filter(b -> b.getSlot().getLab().getCollege().getId().equals(college.getId()))   // R13
                .orElseThrow(() -> new NotFoundException("We couldn't find that booking."));
        if (booking.getStatus() != BookingStatus.APPROVED) {
            throw new RuleException("You can only report a student whose booking you approved.");
        }
        if (!booking.getSlot().hasStartedAt(LocalDateTime.now(clock))) {
            throw new RuleException("You can report a student once their session has started.");
        }
        if (reports.existsByBookingId(booking.getId())) {
            throw new RuleException("You already reported this booking.");
        }
        return booking;
    }

    private AppUser collegeAccount(Long accountId) {
        return users.findById(accountId)
                .filter(AppUser::isCollege)
                .orElseThrow(() -> new NotFoundException("We couldn't find your college account."));
    }

    // ---------- main admin ----------

    /** A null status means every report, newest first. Otherwise oldest first, so nothing waits forever. */
    @Transactional(readOnly = true)
    public List<ReportView> reportsForAdmin(ReportStatus status) {
        List<StudentReport> rows = status == null
                ? reports.findAllByOrderByCreatedAtDesc()
                : reports.findByStatusOrderByCreatedAtAsc(status);
        return rows.stream().map(ReportView::of).toList();
    }

    @Transactional(readOnly = true)
    public long openReportCount() {
        return reports.countByStatus(ReportStatus.OPEN);
    }

    @Transactional(readOnly = true)
    public ReportView report(Long reportId) {
        return reports.findWithDetailsById(reportId).map(ReportView::of)
                .orElseThrow(() -> new NotFoundException("We couldn't find that report."));
    }

    /** The main admin decides no action is needed. */
    @Transactional
    public void dismiss(Long adminId, Long reportId, String note) {
        AppUser admin = users.findById(adminId).filter(AppUser::isAdmin)
                .orElseThrow(() -> new NotFoundException("We couldn't find your account."));
        StudentReport report = reports.findById(reportId)
                .orElseThrow(() -> new NotFoundException("We couldn't find that report."));
        report.dismiss(admin, note, LocalDateTime.now(clock));
    }
}
