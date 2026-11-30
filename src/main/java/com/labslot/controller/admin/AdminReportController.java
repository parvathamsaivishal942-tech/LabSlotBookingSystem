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

import com.labslot.domain.ReportStatus;
import com.labslot.dto.BlockForm;
import com.labslot.dto.view.ReportView;
import com.labslot.exception.RuleException;
import com.labslot.security.AppUserDetails;
import com.labslot.service.ReportService;
import com.labslot.service.StudentBlockService;

/** The main admin's reports inbox (D-28): open reports first, each with the student's full record. */
@Controller
@RequestMapping("/admin/reports")
public class AdminReportController {

    static final String ALL = "ALL";

    private final ReportService reportService;
    private final StudentBlockService blockService;

    public AdminReportController(ReportService reportService, StudentBlockService blockService) {
        this.reportService = reportService;
        this.blockService = blockService;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "OPEN") String status, Model model) {
        String upper = status.trim().toUpperCase();
        boolean known = ALL.equals(upper) || Arrays.stream(ReportStatus.values()).anyMatch(s -> s.name().equals(upper));
        String filter = known ? upper : ReportStatus.OPEN.name();
        model.addAttribute("filter", filter);
        model.addAttribute("reports", reportService.reportsForAdmin(ALL.equals(filter) ? null : ReportStatus.valueOf(filter)));
        return "admin/reports";
    }

    @GetMapping("/{reportId}")
    public String review(@PathVariable Long reportId, Model model) {
        ReportView report = reportService.report(reportId);
        BlockForm form = new BlockForm();
        form.setReportId(reportId);
        model.addAttribute("report", report);
        model.addAttribute("record", blockService.record(report.studentId()));
        model.addAttribute("form", form);
        return "admin/student";
    }

    @PostMapping("/{reportId}/dismiss")
    public String dismiss(@PathVariable Long reportId, @RequestParam(required = false) String note,
            @AuthenticationPrincipal AppUserDetails me, RedirectAttributes flash) {
        try {
            reportService.dismiss(me.getId(), reportId, note);
            flash.addFlashAttribute("message", "Report dismissed. No action was taken against the student.");
        } catch (RuleException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/reports";
    }
}
