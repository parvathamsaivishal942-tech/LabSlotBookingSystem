package com.labslot.controller.college;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.labslot.domain.ReportCategory;
import com.labslot.dto.ReportForm;
import com.labslot.exception.CollegeInactiveException;
import com.labslot.exception.RuleException;
import com.labslot.security.AppUserDetails;
import com.labslot.service.ReportService;

import jakarta.validation.Valid;

/** A college reports a student from one of its approved, started bookings (D-28, R17). */
@Controller
@RequestMapping("/college/reports")
public class CollegeReportController {

    private final ReportService reportService;

    public CollegeReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping
    public String list(@AuthenticationPrincipal AppUserDetails me, Model model) {
        model.addAttribute("reports", reportService.reportsByCollege(me.getId()));
        return "college/reports";
    }

    @GetMapping("/new")
    public String newReport(@RequestParam Long bookingId, @AuthenticationPrincipal AppUserDetails me,
            Model model, RedirectAttributes flash) {
        try {
            model.addAttribute("booking", reportService.reportableBooking(me.getId(), bookingId));
        } catch (CollegeInactiveException e) {
            throw e;
        } catch (RuleException e) {
            flash.addFlashAttribute("error", e.getMessage());
            return "redirect:/college/bookings?status=APPROVED";
        }
        ReportForm form = new ReportForm();
        form.setBookingId(bookingId);
        model.addAttribute("form", form);
        model.addAttribute("categories", ReportCategory.values());
        return "college/report-form";
    }

    @PostMapping
    public String file(@Valid @ModelAttribute("form") ReportForm form, BindingResult result,
            @AuthenticationPrincipal AppUserDetails me, Model model, RedirectAttributes flash) {
        try {
            if (result.hasErrors()) {
                if (form.getBookingId() == null) {
                    return "redirect:/college/bookings?status=APPROVED";
                }
                model.addAttribute("booking", reportService.reportableBooking(me.getId(), form.getBookingId()));
                model.addAttribute("categories", ReportCategory.values());
                return "college/report-form";
            }
            reportService.file(me.getId(), form);
        } catch (CollegeInactiveException e) {
            throw e;
        } catch (RuleException e) {
            flash.addFlashAttribute("error", e.getMessage());
            return "redirect:/college/bookings?status=APPROVED";
        }
        flash.addFlashAttribute("message", "Report sent. The main admin will review it.");
        return "redirect:/college/reports";
    }
}
