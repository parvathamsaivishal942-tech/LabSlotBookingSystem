package com.labslot.controller.admin;

import java.util.Arrays;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.labslot.domain.BookingStatus;
import com.labslot.service.BookingService;

/** The main admin's read-only overview of every booking. Each college approves its own labs' requests (D-24). */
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

    /** Anything that isn't a known status (or ALL) falls back to PENDING. */
    static String normalise(String status) {
        String upper = status == null ? "" : status.trim().toUpperCase();
        boolean known = ALL.equals(upper) || Arrays.stream(BookingStatus.values()).anyMatch(s -> s.name().equals(upper));
        return known ? upper : BookingStatus.PENDING.name();
    }
}
