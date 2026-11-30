package com.labslot.controller.college;

import java.util.Arrays;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.labslot.domain.BookingStatus;
import com.labslot.domain.College;
import com.labslot.exception.CollegeInactiveException;
import com.labslot.exception.RuleException;
import com.labslot.security.AppUserDetails;
import com.labslot.service.BookingService;
import com.labslot.service.CollegeService;
import com.labslot.service.ReportService;

/** A college's booking requests for its own labs: list, approve, reject (D-24, R13, R14). */
@Controller
@RequestMapping("/college/bookings")
public class CollegeBookingController {

    static final String ALL = "ALL";

    private final BookingService bookingService;
    private final CollegeService collegeService;
    private final ReportService reportService;

    public CollegeBookingController(BookingService bookingService, CollegeService collegeService,
            ReportService reportService) {
        this.bookingService = bookingService;
        this.collegeService = collegeService;
        this.reportService = reportService;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "PENDING") String status,
            @AuthenticationPrincipal AppUserDetails me, Model model) {
        College college = collegeService.collegeOf(me.getId());
        String filter = normalise(status);
        BookingStatus selected = ALL.equals(filter) ? null : BookingStatus.valueOf(filter);

        model.addAttribute("collegeName", college.getName());
        model.addAttribute("filter", filter);
        model.addAttribute("statuses", BookingStatus.values());
        model.addAttribute("counts", bookingService.requestCountsForCollege(college.getId()));
        model.addAttribute("requests", bookingService.requestsForCollege(college.getId(), selected));
        model.addAttribute("reportedIds", reportService.reportedBookingIds(college.getId()));
        return "college/bookings";
    }

    @PostMapping("/{bookingId}/approve")
    public String approve(@PathVariable Long bookingId, @RequestParam(defaultValue = "PENDING") String status,
            @AuthenticationPrincipal AppUserDetails me, RedirectAttributes flash) {
        try {
            bookingService.approve(me.getId(), bookingId);
            flash.addFlashAttribute("message", "Request approved. The student can see it in My bookings.");
        } catch (CollegeInactiveException e) {
            throw e;
        } catch (RuleException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/college/bookings?status=" + normalise(status);
    }

    @PostMapping("/{bookingId}/reject")
    public String reject(@PathVariable Long bookingId, @RequestParam(defaultValue = "PENDING") String status,
            @AuthenticationPrincipal AppUserDetails me, RedirectAttributes flash) {
        try {
            bookingService.reject(me.getId(), bookingId);
            flash.addFlashAttribute("message", "Request rejected. The seat is free again.");
        } catch (CollegeInactiveException e) {
            throw e;
        } catch (RuleException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/college/bookings?status=" + normalise(status);
    }

    /** Anything that isn't a known status (or ALL) falls back to PENDING. */
    static String normalise(String status) {
        String upper = status == null ? "" : status.trim().toUpperCase();
        boolean known = ALL.equals(upper) || Arrays.stream(BookingStatus.values()).anyMatch(s -> s.name().equals(upper));
        return known ? upper : BookingStatus.PENDING.name();
    }
}
