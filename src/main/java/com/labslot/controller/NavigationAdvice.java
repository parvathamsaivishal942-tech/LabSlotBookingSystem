package com.labslot.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.labslot.security.AppUserDetails;
import com.labslot.service.AdminCatalogService;
import com.labslot.service.CollegeService;
import com.labslot.service.ReportService;
import com.labslot.service.StudentBlockService;
import com.labslot.dto.view.BlockView;

import jakarta.servlet.http.HttpServletRequest;

/** Gives every page what the navbar needs: the current path, and for the main admin, pending colleges. */
@ControllerAdvice
public class NavigationAdvice {

    private final AdminCatalogService adminCatalog;
    private final CollegeService collegeService;
    private final ReportService reportService;
    private final StudentBlockService blockService;

    public NavigationAdvice(AdminCatalogService adminCatalog, CollegeService collegeService,
            ReportService reportService, StudentBlockService blockService) {
        this.adminCatalog = adminCatalog;
        this.collegeService = collegeService;
        this.reportService = reportService;
        this.blockService = blockService;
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

    /** For the main admin: reports waiting for review. Null for everyone else. */
    @ModelAttribute("openReportCount")
    public Long openReportCount(Authentication authentication) {
        return hasRole(authentication, "ROLE_ADMIN") ? reportService.openReportCount() : null;
    }

    /**
     * For a blocked student: their active block, shown as a notice on every page (R19).
     * The view carries only the admin's reason and the end date (R21).
     */
    @ModelAttribute("studentBlock")
    public BlockView studentBlock(Authentication authentication) {
        if (hasRole(authentication, "ROLE_STUDENT") && authentication.getPrincipal() instanceof AppUserDetails me) {
            return blockService.activeBlockFor(me.getId()).orElse(null);
        }
        return null;
    }

    private static boolean hasRole(Authentication authentication, String role) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> role.equals(a.getAuthority()));
    }
}
