package com.labslot.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.labslot.exception.BookingRuleException;
import com.labslot.security.AppUserDetails;
import com.labslot.service.BookingService;
import com.labslot.service.CatalogService;

/** Student browsing pages: home, colleges, labs and slots. Booking itself is in BookingController. */
@Controller
public class StudentController {

    private final CatalogService catalog;
    private final BookingService bookingService;

    public StudentController(CatalogService catalog, BookingService bookingService) {
        this.catalog = catalog;
        this.bookingService = bookingService;
    }

    @GetMapping("/student")
    public String home(@AuthenticationPrincipal AppUserDetails me, Model model) {
        model.addAttribute("home", bookingService.homeFor(me.getId()));
        return "student/home";
    }

    @GetMapping("/colleges")
    public String colleges(@AuthenticationPrincipal AppUserDetails me, Model model) {
        model.addAttribute("colleges", catalog.collegesFor(me.getId()));
        return "student/colleges";
    }

    @GetMapping("/colleges/{collegeId}/labs")
    public String labs(@PathVariable Long collegeId, @AuthenticationPrincipal AppUserDetails me,
            Model model, RedirectAttributes flash) {
        try {
            model.addAttribute("page", catalog.labsAt(collegeId, me.getId()));
            return "student/labs";
        } catch (BookingRuleException e) {
            flash.addFlashAttribute("error", e.getMessage());
            return "redirect:/colleges";
        }
    }

    @GetMapping("/labs/{labId}/slots")
    public String slots(@PathVariable Long labId, @AuthenticationPrincipal AppUserDetails me,
            Model model, RedirectAttributes flash) {
        try {
            model.addAttribute("page", catalog.slotsFor(labId, me.getId()));
            return "student/slots";
        } catch (BookingRuleException e) {
            flash.addFlashAttribute("error", e.getMessage());
            return "redirect:/colleges";
        }
    }
}
