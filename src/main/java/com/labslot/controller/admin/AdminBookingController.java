package com.labslot.controller.admin;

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
import com.labslot.exception.BookingRuleException;
import com.labslot.security.AppUserDetails;
import com.labslot.service.BookingService;

/** Booking requests: list with a status filter, approve and reject. */
@Controller
@RequestMapping("/admin/bookings")
public class AdminBookingController {

    static final String ALL = "ALL";

    private final BookingService bookingService;

    public AdminBookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "PENDING") String status, Model model) {
        String filter = normalise(status);
        BookingStatus selected = ALL.equals(filter) ? null : BookingStatus.valueOf(filter);

        model.addAttribute("filter", filter);
        model.addAttribute("statuses", BookingStatus.values());
        model.addAttribute("counts", bookingService.requestCounts());
        model.addAttribute("requests", bookingService.requests(selected));
        return "admin/bookings";
    }

    @PostMapping("/{bookingId}/approve")
    public String approve(@PathVariable Long bookingId, @RequestParam(defaultValue = "PENDING") String status,
            @AuthenticationPrincipal AppUserDetails me, RedirectAttributes flash) {
        try {
            bookingService.approve(me.getId(), bookingId);
            flash.addFlashAttribute("message", "Request approved. The student can see it in My bookings.");
        } catch (BookingRuleException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return backTo(status);
    }

    @PostMapping("/{bookingId}/reject")
    public String reject(@PathVariable Long bookingId, @RequestParam(defaultValue = "PENDING") String status,
            @AuthenticationPrincipal AppUserDetails me, RedirectAttributes flash) {
        try {
            bookingService.reject(me.getId(), bookingId);
            flash.addFlashAttribute("message", "Request rejected. The seat is free again.");
        } catch (BookingRuleException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return backTo(status);
    }

    private static String backTo(String status) {
        return "redirect:/admin/bookings?status=" + normalise(status);
    }

    /** Anything that isn't a known status (or ALL) falls back to PENDING. */
    private static String normalise(String status) {
        String upper = status == null ? "" : status.trim().toUpperCase();
        boolean known = ALL.equals(upper) || Arrays.stream(BookingStatus.values()).anyMatch(s -> s.name().equals(upper));
        return known ? upper : BookingStatus.PENDING.name();
    }
}
