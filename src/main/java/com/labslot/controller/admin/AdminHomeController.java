package com.labslot.controller.admin;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** /admin goes straight to the work that's waiting: pending booking requests. */
@Controller
public class AdminHomeController {

    @GetMapping("/admin")
    public String home() {
        return "redirect:/admin/bookings?status=PENDING";
    }
}
