package com.labslot.controller;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

import com.labslot.security.RoleBasedSuccessHandler;

/** Public pages: the landing page and the login form. Spring Security handles POST /login itself. */
@Controller
public class HomeController {

    @GetMapping("/")
    public String landing() {
        return "public/index";
    }

    @GetMapping("/login")
    public String login(Authentication authentication) {
        if (isLoggedIn(authentication)) {
            return "redirect:" + RoleBasedSuccessHandler.homeFor(authentication);
        }
        return "public/login";
    }

    static boolean isLoggedIn(Authentication authentication) {
        return authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
    }
}
