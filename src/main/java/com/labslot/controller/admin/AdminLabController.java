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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.labslot.domain.Lab;
import com.labslot.dto.LabForm;
import com.labslot.exception.FieldRuleException;
import com.labslot.exception.RuleException;
import com.labslot.security.AppUserDetails;
import com.labslot.service.AdminCatalogService;
import com.labslot.service.LabRemovalService;

import jakarta.validation.Valid;

/** Labs grouped by college, and the "Add a lab" form. */
@Controller
@RequestMapping("/admin/labs")
public class AdminLabController {

    private final AdminCatalogService catalog;
    private final LabRemovalService labRemoval;

    public AdminLabController(AdminCatalogService catalog, LabRemovalService labRemoval) {
        this.catalog = catalog;
        this.labRemoval = labRemoval;
    }

    /** Remove any lab (D-27): delete it if it never had a booking, otherwise archive it. */
    @PostMapping("/{labId}/remove")
    public String remove(@PathVariable Long labId, @AuthenticationPrincipal AppUserDetails me, RedirectAttributes flash) {
        try {
            flash.addFlashAttribute("message", labRemoval.removeByAdmin(me.getId(), labId).message());
        } catch (RuleException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/labs";
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("groups", catalog.labsByCollege());
        return "admin/labs";
    }

    @GetMapping("/new")
    public String newLab(@RequestParam(required = false) Long collegeId, Model model) {
        LabForm form = new LabForm();
        form.setCollegeId(collegeId);
        model.addAttribute("form", form);
        return formPage(model);
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") LabForm form, BindingResult result,
            Model model, RedirectAttributes flash) {
        if (result.hasErrors()) {
            return formPage(model);
        }
        try {
            Lab lab = catalog.createLab(form);
            flash.addFlashAttribute("message", lab.getName() + " was added. Add slots so students can book it.");
            return "redirect:/admin/labs";
        } catch (FieldRuleException e) {
            result.rejectValue(e.getField(), "rule", e.getMessage());
            return formPage(model);
        }
    }

    private String formPage(Model model) {
        model.addAttribute("colleges", catalog.colleges());
        return "admin/lab-form";
    }
}
