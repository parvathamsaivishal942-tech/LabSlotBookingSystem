package com.labslot.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.labslot.security.AppUserDetails;

/**
 * Student pages. Phase 3 has only the home page so login has somewhere to land.
 * Phase 4 adds colleges, labs, slots and bookings.
 */
@Controller
public class StudentController {

    @GetMapping("/student")
    public String home(@AuthenticationPrincipal AppUserDetails me, Model model) {
        model.addAttribute("name", me.getDisplayName());
        return "student/home";
    }
}
