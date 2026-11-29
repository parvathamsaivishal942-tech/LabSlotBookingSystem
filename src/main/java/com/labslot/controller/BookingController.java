package com.labslot.controller;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.labslot.dto.view.BookingView;
import com.labslot.exception.BookingRuleException;
import com.labslot.security.AppUserDetails;
import com.labslot.service.BookingService;

/** The waiter for bookings: takes the click, asks BookingService, and shows the result. No rules here. */
@Controller
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    /**
     * @param labId only used to send the student back to the right slot list if the booking is refused
     */
    @PostMapping("/slots/{slotId}/book")
    public String book(@PathVariable Long slotId, @RequestParam(required = false) Long labId,
            @AuthenticationPrincipal AppUserDetails me, RedirectAttributes flash) {
        try {
            bookingService.book(me.getId(), slotId);
        } catch (BookingRuleException e) {
            flash.addFlashAttribute("error", e.getMessage());
            return labId != null ? "redirect:/labs/" + labId + "/slots" : "redirect:/colleges";
        }
        flash.addFlashAttribute("message", "Booking request sent. An admin will approve or reject it soon.");
        return "redirect:/bookings";
    }

    @GetMapping("/bookings")
    public String myBookings(@RequestParam(defaultValue = "upcoming") String view,
            @AuthenticationPrincipal AppUserDetails me, Model model) {
        boolean past = "past".equals(view);
        List<BookingView> all = bookingService.bookingsFor(me.getId());

        model.addAttribute("view", past ? "past" : "upcoming");
        model.addAttribute("bookings", all.stream().filter(b -> b.started() == past).toList());
        model.addAttribute("upcomingCount", all.stream().filter(b -> !b.started()).count());
        model.addAttribute("pastCount", all.stream().filter(BookingView::started).count());
        return "student/bookings";
    }

    @PostMapping("/bookings/{bookingId}/cancel")
    public String cancel(@PathVariable Long bookingId, @AuthenticationPrincipal AppUserDetails me,
            RedirectAttributes flash) {
        try {
            bookingService.cancel(me.getId(), bookingId);
            flash.addFlashAttribute("message", "Booking cancelled. The seat is free for someone else now.");
        } catch (BookingRuleException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/bookings";
    }
}
