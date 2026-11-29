package com.labslot.controller.admin;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.labslot.domain.College;
import com.labslot.dto.CollegeForm;
import com.labslot.exception.FieldRuleException;
import com.labslot.service.AdminCatalogService;

import jakarta.validation.Valid;

/** The college list, with an "Add a college" form on the same page. */
@Controller
@RequestMapping("/admin/colleges")
public class AdminCollegeController {

    private final AdminCatalogService catalog;

    public AdminCollegeController(AdminCatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("form", new CollegeForm());
        return page(model);
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") CollegeForm form, BindingResult result,
            Model model, RedirectAttributes flash) {
        if (result.hasErrors()) {
            return page(model);
        }
        try {
            College college = catalog.createCollege(form);
            flash.addFlashAttribute("message", college.getName() + " was added. Add its labs next.");
            return "redirect:/admin/colleges";
        } catch (FieldRuleException e) {
            result.rejectValue(e.getField(), "rule", e.getMessage());
            return page(model);
        }
    }

    private String page(Model model) {
        model.addAttribute("colleges", catalog.colleges());
        return "admin/colleges";
    }
}
