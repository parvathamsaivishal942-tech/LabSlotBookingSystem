package com.labslot.exception;

import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Turns "not found" problems into a friendly 404 page instead of a Whitelabel error (bug B6).
 * Rule violations (BookingRuleException) are handled in controllers, which redirect back with a message.
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String notFound(NotFoundException e, Model model) {
        model.addAttribute("reason", e.getMessage());
        return "error/404";
    }

    /** A college suspended while its account was logged in (R12). */
    @ExceptionHandler(CollegeInactiveException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String collegeInactive(CollegeInactiveException e, Model model) {
        model.addAttribute("reason", e.getMessage());
        return "college/inactive";
    }

    /** For example /labs/abc/slots, where "abc" isn't a number. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String badId(Model model) {
        model.addAttribute("reason", "That link doesn't look right.");
        return "error/404";
    }
}
