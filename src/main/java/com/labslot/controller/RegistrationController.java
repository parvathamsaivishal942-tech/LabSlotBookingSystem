package com.labslot.controller;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.labslot.dto.RegisterForm;
import com.labslot.exception.EmailAlreadyRegisteredException;
import com.labslot.exception.NotFoundException;
import com.labslot.repository.CollegeRepository;
import com.labslot.security.RoleBasedSuccessHandler;
import com.labslot.service.RegistrationService;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/register")
public class RegistrationController {

    private final RegistrationService registrationService;
    private final CollegeRepository colleges;

    public RegistrationController(RegistrationService registrationService, CollegeRepository colleges) {
        this.registrationService = registrationService;
        this.colleges = colleges;
    }

    @GetMapping
    public String showForm(Authentication authentication, Model model) {
        if (HomeController.isLoggedIn(authentication)) {
            return "redirect:" + RoleBasedSuccessHandler.homeFor(authentication);
        }
        model.addAttribute("form", new RegisterForm());
        return showPage(model);
    }

    @PostMapping
    public String register(@Valid @ModelAttribute("form") RegisterForm form, BindingResult result,
            Model model, RedirectAttributes flash) {
        if (result.hasErrors()) {
            return showPage(model);
        }
        try {
            registrationService.registerStudent(form);
        } catch (EmailAlreadyRegisteredException | DataIntegrityViolationException e) {
            // The database's unique email rule also catches two sign-ups racing each other.
            result.rejectValue("email", "taken", "An account with this email already exists. Try logging in.");
            return showPage(model);
        } catch (NotFoundException e) {
            result.rejectValue("collegeId", "missing", e.getMessage());
            return showPage(model);
        }
        flash.addFlashAttribute("message", "Your account is ready. Log in to start booking.");
        return "redirect:/login";
    }

    private String showPage(Model model) {
        model.addAttribute("colleges", colleges.findAllByOrderByNameAsc());
        return "public/register";
    }
}
