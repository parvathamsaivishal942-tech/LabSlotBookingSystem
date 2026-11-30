package com.labslot.controller.college;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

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
import com.labslot.domain.Slot;
import com.labslot.dto.CollegeLabForm;
import com.labslot.dto.SlotForm;
import com.labslot.exception.CollegeInactiveException;
import com.labslot.exception.FieldRuleException;
import com.labslot.exception.RuleException;
import com.labslot.security.AppUserDetails;
import com.labslot.service.CollegeService;
import com.labslot.service.LabRemovalService;

import jakarta.validation.Valid;

/** A college's own labs and slots (D-26, R13). New labs go live immediately. */
@Controller
@RequestMapping("/college")
public class CollegeLabController {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH);

    private final CollegeService collegeService;
    private final LabRemovalService labRemoval;

    public CollegeLabController(CollegeService collegeService, LabRemovalService labRemoval) {
        this.collegeService = collegeService;
        this.labRemoval = labRemoval;
    }

    /** Remove one of the college's own labs (D-27, R13). */
    @PostMapping("/labs/{labId}/remove")
    public String remove(@PathVariable Long labId, @AuthenticationPrincipal AppUserDetails me, RedirectAttributes flash) {
        try {
            flash.addFlashAttribute("message", labRemoval.removeByCollege(me.getId(), labId).message());
        } catch (CollegeInactiveException e) {
            throw e;
        } catch (RuleException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/college/labs";
    }

    @GetMapping("/labs")
    public String labs(@AuthenticationPrincipal AppUserDetails me, Model model) {
        model.addAttribute("collegeName", collegeService.collegeOf(me.getId()).getName());
        model.addAttribute("labs", collegeService.myLabs(me.getId()));
        return "college/labs";
    }

    @GetMapping("/labs/new")
    public String newLab(@AuthenticationPrincipal AppUserDetails me, Model model) {
        collegeService.collegeOf(me.getId());
        model.addAttribute("form", new CollegeLabForm());
        return "college/lab-form";
    }

    @PostMapping("/labs")
    public String createLab(@Valid @ModelAttribute("form") CollegeLabForm form, BindingResult result,
            @AuthenticationPrincipal AppUserDetails me, RedirectAttributes flash) {
        if (result.hasErrors()) {
            return "college/lab-form";
        }
        try {
            Lab lab = collegeService.createLab(me.getId(), form);
            flash.addFlashAttribute("message", lab.getName() + " was added and students can see it now. Add slots next.");
            return "redirect:/college/labs";
        } catch (FieldRuleException e) {
            result.rejectValue(e.getField(), "rule", e.getMessage());
            return "college/lab-form";
        }
    }

    @GetMapping("/slots/new")
    public String newSlot(@RequestParam(required = false) Long labId, @AuthenticationPrincipal AppUserDetails me,
            Model model) {
        SlotForm form = new SlotForm();
        form.setLabId(labId);
        model.addAttribute("form", form);
        return slotPage(me, model);
    }

    @PostMapping("/slots")
    public String createSlot(@Valid @ModelAttribute("form") SlotForm form, BindingResult result,
            @AuthenticationPrincipal AppUserDetails me, Model model, RedirectAttributes flash) {
        if (result.hasErrors()) {
            return slotPage(me, model);
        }
        try {
            Slot slot = collegeService.createSlot(me.getId(), form);
            flash.addFlashAttribute("message", "Slot added: " + slot.getLab().getName() + ", "
                    + DAY.format(slot.getDate()) + ", " + slot.getStartTime() + " – " + slot.getEndTime() + ".");
            return "redirect:/college/labs";
        } catch (FieldRuleException e) {
            result.rejectValue(e.getField(), "rule", e.getMessage());
            return slotPage(me, model);
        }
    }

    private String slotPage(AppUserDetails me, Model model) {
        model.addAttribute("labs", collegeService.myLabsForSlotForm(me.getId()));
        return "college/slot-form";
    }
}
