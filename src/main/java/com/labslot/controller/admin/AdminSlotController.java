package com.labslot.controller.admin;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.labslot.domain.Slot;
import com.labslot.dto.SlotForm;
import com.labslot.exception.FieldRuleException;
import com.labslot.service.AdminCatalogService;

import jakarta.validation.Valid;

/** The "Add a slot" form. */
@Controller
@RequestMapping("/admin/slots")
public class AdminSlotController {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH);

    private final AdminCatalogService catalog;

    public AdminSlotController(AdminCatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/new")
    public String newSlot(@RequestParam(required = false) Long labId, Model model) {
        SlotForm form = new SlotForm();
        form.setLabId(labId);
        model.addAttribute("form", form);
        return formPage(model);
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") SlotForm form, BindingResult result,
            Model model, RedirectAttributes flash) {
        if (result.hasErrors()) {
            return formPage(model);
        }
        try {
            Slot slot = catalog.createSlot(form);
            flash.addFlashAttribute("message", "Slot added: " + slot.getLab().getName() + ", "
                    + DAY.format(slot.getDate()) + ", " + slot.getStartTime() + " – " + slot.getEndTime() + ".");
            return "redirect:/admin/labs";
        } catch (FieldRuleException e) {
            result.rejectValue(e.getField(), "rule", e.getMessage());
            return formPage(model);
        }
    }

    private String formPage(Model model) {
        model.addAttribute("labs", catalog.allLabs());
        return "admin/slot-form";
    }
}
