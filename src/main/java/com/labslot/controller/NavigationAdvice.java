package com.labslot.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.labslot.service.AdminCatalogService;

import jakarta.servlet.http.HttpServletRequest;

/** Gives every page what the navbar needs: the current path, and for the main admin, pending colleges. */
@ControllerAdvice
public class NavigationAdvice {

    private final AdminCatalogService adminCatalog;

    public NavigationAdvice(AdminCatalogService adminCatalog) {
        this.adminCatalog = adminCatalog;
    }

    @ModelAttribute("currentPath")
    public String currentPath(HttpServletRequest request) {
        return request.getRequestURI().substring(request.getContextPath().length());
    }

    /** Null for everyone except the main admin, so other pages don't pay for the query. */
    @ModelAttribute("pendingCollegeCount")
    public Long pendingCollegeCount(Authentication authentication) {
        boolean admin = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        return admin ? adminCatalog.pendingCollegeCount() : null;
    }
}
