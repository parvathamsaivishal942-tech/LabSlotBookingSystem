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

import com.labslot.dto.CollegeRegisterForm;
import com.labslot.dto.RegisterForm;
import com.labslot.exception.EmailAlreadyRegisteredException;
import com.labslot.exception.FieldRuleException;
import com.labslot.exception.NotFoundException;
import com.labslot.security.RoleBasedSuccessHandler;
import com.labslot.service.RegistrationService;

import jakarta.validation.Valid;

/** Sign-up pages: students at /register, colleges at /register/college. */
@Controller
@RequestMapping("/register")
public class RegistrationController {

    private static final String EMAIL_TAKEN = "An account with this email already exists. Try logging in.";

    private final RegistrationService registrationService;

    public RegistrationController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    // ---------- students ----------

    @GetMapping
    public String showForm(Authentication authentication, Model model) {
        if (HomeController.isLoggedIn(authentication)) {
            return "redirect:" + RoleBasedSuccessHandler.homeFor(authentication);
        }
        model.addAttribute("form", new RegisterForm());
        return studentPage(model);
    }

    @PostMapping
    public String register(@Valid @ModelAttribute("form") RegisterForm form, BindingResult result,
            Model model, RedirectAttributes flash) {
        if (result.hasErrors()) {
            return studentPage(model);
        }
        try {
            registrationService.registerStudent(form);
        } catch (EmailAlreadyRegisteredException | DataIntegrityViolationException e) {
            // The database's unique email rule also catches two sign-ups racing each other.
            result.rejectValue("email", "taken", EMAIL_TAKEN);
            return studentPage(model);
        } catch (NotFoundException e) {
            result.rejectValue("collegeId", "missing", e.getMessage());
            return studentPage(model);
        }
        flash.addFlashAttribute("message", "Your account is ready. Log in to start booking.");
        return "redirect:/login";
    }

    private String studentPage(Model model) {
        model.addAttribute("colleges", registrationService.collegesStudentsCanJoin());
        return "public/register";
    }

    // ---------- colleges ----------

    @GetMapping("/college")
    public String showCollegeForm(Authentication authentication, Model model) {
        if (HomeController.isLoggedIn(authentication)) {
            return "redirect:" + RoleBasedSuccessHandler.homeFor(authentication);
        }
        model.addAttribute("form", new CollegeRegisterForm());
        return "public/register-college";
    }

    @PostMapping("/college")
    public String registerCollege(@Valid @ModelAttribute("form") CollegeRegisterForm form, BindingResult result,
            RedirectAttributes flash) {
        if (result.hasErrors()) {
            return "public/register-college";
        }
        try {
            registrationService.registerCollege(form);
        } catch (EmailAlreadyRegisteredException e) {
            result.rejectValue("email", "taken", EMAIL_TAKEN);
            return "public/register-college";
        } catch (FieldRuleException e) {
            result.rejectValue(e.getField(), "rule", e.getMessage());
            return "public/register-college";
        } catch (DataIntegrityViolationException e) {
            result.rejectValue("email", "taken", EMAIL_TAKEN);
            return "public/register-college";
        }
        flash.addFlashAttribute("message", "Thanks! " + form.getCollegeName().trim()
                + " is registered and waiting for the main admin's approval. You can log in once it's approved.");
        return "redirect:/login";
    }
}
