package com.labslot.controller.college;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.labslot.exception.RuleException;
import com.labslot.security.AppUserDetails;
import com.labslot.service.CollegeService;

/** The college account's home page (D-23). */
@Controller
public class CollegeHomeController {

    private final CollegeService collegeService;

    public CollegeHomeController(CollegeService collegeService) {
        this.collegeService = collegeService;
    }

    @GetMapping("/college")
    public String home(@AuthenticationPrincipal AppUserDetails me, Model model) {
        try {
            model.addAttribute("home", collegeService.dashboard(me.getId()));
            return "college/home";
        } catch (RuleException e) {
            model.addAttribute("reason", e.getMessage());
            return "college/inactive";
        }
    }
}
