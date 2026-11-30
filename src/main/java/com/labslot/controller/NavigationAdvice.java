package com.labslot.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.labslot.security.AppUserDetails;
import com.labslot.service.AdminCatalogService;
import com.labslot.service.CollegeService;

import jakarta.servlet.http.HttpServletRequest;

/** Gives every page what the navbar needs: the current path, and for the main admin, pending colleges. */
@ControllerAdvice
public class NavigationAdvice {

    private final AdminCatalogService adminCatalog;
    private final CollegeService collegeService;

    public NavigationAdvice(AdminCatalogService adminCatalog, CollegeService collegeService) {
        this.adminCatalog = adminCatalog;
        this.collegeService = collegeService;
    }

    @ModelAttribute("currentPath")
    public String currentPath(HttpServletRequest request) {
        return request.getRequestURI().substring(request.getContextPath().length());
    }

    /** Null for everyone except the main admin, so other pages don't pay for the query. */
    @ModelAttribute("pendingCollegeCount")
    public Long pendingCollegeCount(Authentication authentication) {
        return hasRole(authentication, "ROLE_ADMIN") ? adminCatalog.pendingCollegeCount() : null;
    }

    /** For a college account: how many requests for its labs are waiting. Null for everyone else. */
    @ModelAttribute("pendingRequestCount")
    public Long pendingRequestCount(Authentication authentication) {
        if (hasRole(authentication, "ROLE_COLLEGE") && authentication.getPrincipal() instanceof AppUserDetails me) {
            return collegeService.pendingRequestCount(me.getCollegeId());
        }
        return null;
    }

    private static boolean hasRole(Authentication authentication, String role) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> role.equals(a.getAuthority()));
    }
}
