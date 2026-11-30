package com.labslot.controller.admin;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.labslot.dto.BlockForm;
import com.labslot.exception.FieldRuleException;
import com.labslot.exception.RuleException;
import com.labslot.security.AppUserDetails;
import com.labslot.service.ReportService;
import com.labslot.service.StudentBlockService;

import jakarta.validation.Valid;

/** A student's full record, and blocking or unblocking them (R18). Only the main admin gets here. */
@Controller
@RequestMapping("/admin/students")
public class AdminStudentController {

    private final StudentBlockService blockService;
    private final ReportService reportService;

    public AdminStudentController(StudentBlockService blockService, ReportService reportService) {
        this.blockService = blockService;
        this.reportService = reportService;
    }

    @GetMapping("/{studentId}")
    public String record(@PathVariable Long studentId, Model model) {
        model.addAttribute("record", blockService.record(studentId));
        model.addAttribute("form", new BlockForm());
        return "admin/student";
    }

    @PostMapping("/{studentId}/block")
    public String block(@PathVariable Long studentId, @Valid @ModelAttribute("form") BlockForm form,
            BindingResult result, @AuthenticationPrincipal AppUserDetails me, Model model, RedirectAttributes flash) {
        if (!result.hasErrors()) {
            try {
                int cancelled = blockService.block(me.getId(), studentId, form);
                flash.addFlashAttribute("message", "Student blocked. " + (cancelled == 0
                        ? "They had no upcoming bookings."
                        : cancelled + (cancelled == 1 ? " upcoming booking was" : " upcoming bookings were")
                                + " cancelled and the seats freed."));
                return backTo(studentId, form.getReportId());
            } catch (FieldRuleException e) {
                result.rejectValue(e.getField(), "rule", e.getMessage());
            } catch (RuleException e) {
                flash.addFlashAttribute("error", e.getMessage());
                return backTo(studentId, form.getReportId());
            }
        }
        // Show the same page again with the errors under the fields.
        model.addAttribute("record", blockService.record(studentId));
        if (form.getReportId() != null) {
            model.addAttribute("report", reportService.report(form.getReportId()));
        }
        return "admin/student";
    }

    @PostMapping("/{studentId}/unblock")
    public String unblock(@PathVariable Long studentId, @AuthenticationPrincipal AppUserDetails me,
            RedirectAttributes flash) {
        try {
            blockService.unblock(me.getId(), studentId);
            flash.addFlashAttribute("message", "Student unblocked. They can book labs again.");
        } catch (RuleException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/students/" + studentId;
    }

    private static String backTo(Long studentId, Long reportId) {
        return reportId != null ? "redirect:/admin/reports/" + reportId : "redirect:/admin/students/" + studentId;
    }
}
