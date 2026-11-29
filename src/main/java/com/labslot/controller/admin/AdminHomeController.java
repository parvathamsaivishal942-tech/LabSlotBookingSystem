package com.labslot.controller.admin;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.labslot.security.AppUserDetails;

/**
 * Admin landing page. In Phase 5 this becomes a redirect to the booking requests list.
 */
@Controller
public class AdminHomeController {

    @GetMapping("/admin")
    public String home(@AuthenticationPrincipal AppUserDetails me, Model model) {
        model.addAttribute("name", me.getDisplayName());
        return "admin/home";
    }
}
