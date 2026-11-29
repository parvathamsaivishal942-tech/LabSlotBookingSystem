package com.labslot.controller.admin;

import java.util.Arrays;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.labslot.domain.College;
import com.labslot.domain.CollegeStatus;
import com.labslot.dto.CollegeForm;
import com.labslot.exception.FieldRuleException;
import com.labslot.exception.RuleException;
import com.labslot.service.AdminCatalogService;

import jakarta.validation.Valid;

/**
 * The main admin's college list: filter by status, approve or reject registrations, suspend or
 * reactivate colleges (D-25), and add a college directly.
 */
@Controller
@RequestMapping("/admin/colleges")
public class AdminCollegeController {

    static final String ALL = "ALL";

    private final AdminCatalogService catalog;

    public AdminCollegeController(AdminCatalogService catalog) {
        this.catalog = catalog;
    }

    /** With no filter, open on Pending when something is waiting, otherwise show all. */
    @GetMapping
    public String list(@RequestParam(required = false) String status, Model model) {
        model.addAttribute("form", new CollegeForm());
        return page(status, model);
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") CollegeForm form, BindingResult result,
            @RequestParam(required = false) String status, Model model, RedirectAttributes flash) {
        if (result.hasErrors()) {
            return page(status, model);
        }
        try {
            College college = catalog.createCollege(form);
            flash.addFlashAttribute("message", college.getName() + " was added. Add its labs next.");
            return "redirect:/admin/colleges?status=ALL";
        } catch (FieldRuleException e) {
            result.rejectValue(e.getField(), "rule", e.getMessage());
            return page(status, model);
        }
    }

    @PostMapping("/{collegeId}/approve")
    public String approve(@PathVariable Long collegeId, @RequestParam(required = false) String status,
            RedirectAttributes flash) {
        return change(() -> catalog.approveCollege(collegeId), " is approved. Its account can log in now.", status, flash);
    }

    @PostMapping("/{collegeId}/reject")
    public String reject(@PathVariable Long collegeId, @RequestParam(required = false) String status,
            RedirectAttributes flash) {
        return change(() -> catalog.rejectCollege(collegeId), " was rejected.", status, flash);
    }

    @PostMapping("/{collegeId}/suspend")
    public String suspend(@PathVariable Long collegeId, @RequestParam(required = false) String status,
            RedirectAttributes flash) {
        return change(() -> catalog.suspendCollege(collegeId),
                " is suspended. Students can't see it and its account can't log in.", status, flash);
    }

    @PostMapping("/{collegeId}/reactivate")
    public String reactivate(@PathVariable Long collegeId, @RequestParam(required = false) String status,
            RedirectAttributes flash) {
        return change(() -> catalog.reactivateCollege(collegeId), " is active again.", status, flash);
    }

    private interface CollegeChange {
        College apply();
    }

    private String change(CollegeChange action, String outcome, String status, RedirectAttributes flash) {
        try {
            College college = action.apply();
            flash.addFlashAttribute("message", college.getName() + outcome);
        } catch (RuleException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/colleges?status=" + normalise(status, catalog.collegeCounts());
    }

    private String page(String status, Model model) {
        Map<CollegeStatus, Long> counts = catalog.collegeCounts();
        String filter = normalise(status, counts);
        model.addAttribute("filter", filter);
        model.addAttribute("statuses", CollegeStatus.values());
        model.addAttribute("counts", counts);
        model.addAttribute("colleges", catalog.collegesForAdmin(ALL.equals(filter) ? null : CollegeStatus.valueOf(filter)));
        return "admin/colleges";
    }

    private static String normalise(String status, Map<CollegeStatus, Long> counts) {
        String upper = status == null ? "" : status.trim().toUpperCase();
        if (ALL.equals(upper) || Arrays.stream(CollegeStatus.values()).anyMatch(s -> s.name().equals(upper))) {
            return upper;
        }
        return counts.getOrDefault(CollegeStatus.PENDING, 0L) > 0 ? CollegeStatus.PENDING.name() : ALL;
    }
}
