package com.labslot.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.labslot.domain.AppUser;
import com.labslot.domain.College;
import com.labslot.repository.AppUserRepository;
import com.labslot.repository.CollegeRepository;

/** Checks the rules in SecurityConfig: who may open what, login, logout and CSRF (.planning/07-security.md). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SecurityRulesTest {

    private static final String PASSWORD = "correct-horse-battery";

    @Autowired private MockMvc mvc;
    @Autowired private AppUserRepository users;
    @Autowired private CollegeRepository colleges;
    @Autowired private PasswordEncoder passwordEncoder;

    private AppUserDetails priya;
    private AppUserDetails admin;

    @BeforeEach
    void setUp() {
        College cmr = colleges.findAllByOrderByNameAsc().get(0);
        String hash = passwordEncoder.encode(PASSWORD);
        priya = new AppUserDetails(users.save(AppUser.student("Priya Sharma", "priya@cmr.edu", hash, cmr)));
        admin = new AppUserDetails(users.save(AppUser.admin("Admin", "admin@labslot.local", hash)));
    }

    @Test
    void publicPagesOpenWithoutLoggingIn() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk());
        mvc.perform(get("/login")).andExpect(status().isOk());
        mvc.perform(get("/register")).andExpect(status().isOk());
    }

    @Test
    void privatePagesSendVisitorsToTheLoginPage() throws Exception {
        mvc.perform(get("/student")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrlPattern("**/login"));
        mvc.perform(get("/admin")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void studentsCannotOpenAdminPages() throws Exception {
        mvc.perform(get("/admin").with(user(priya))).andExpect(status().isForbidden());
        mvc.perform(get("/admin/bookings").with(user(priya))).andExpect(status().isForbidden());
    }

    @Test
    void adminsCannotOpenStudentPages() throws Exception {
        mvc.perform(get("/student").with(user(admin))).andExpect(status().isForbidden());
    }

    @Test
    void eachRoleSeesItsOwnHomePage() throws Exception {
        mvc.perform(get("/student").with(user(priya)))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Welcome back, <span>Priya Sharma</span>")));
        mvc.perform(get("/admin").with(user(admin)))
                .andExpect(redirectedUrl("/admin/bookings?status=PENDING"));
        mvc.perform(get("/admin/bookings").with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Booking requests")));
    }

    @Test
    void studentLoginGoesToStudentHome() throws Exception {
        mvc.perform(formLogin("/login").userParameter("email").user("priya@cmr.edu").password(PASSWORD))
                .andExpect(redirectedUrl("/student"))
                .andExpect(authenticated().withRoles("STUDENT"));
    }

    @Test
    void adminLoginGoesToAdminHome() throws Exception {
        mvc.perform(formLogin("/login").userParameter("email").user("admin@labslot.local").password(PASSWORD))
                .andExpect(redirectedUrl("/admin"))
                .andExpect(authenticated().withRoles("ADMIN"));
    }

    @Test
    void loginIgnoresEmailCaseAndSpaces() throws Exception {
        mvc.perform(formLogin("/login").userParameter("email").user("  Priya@CMR.edu ").password(PASSWORD))
                .andExpect(authenticated());
    }

    @Test
    void wrongPasswordOrUnknownEmailGivesTheSameError() throws Exception {
        mvc.perform(formLogin("/login").userParameter("email").user("priya@cmr.edu").password("wrong-password"))
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());
        mvc.perform(formLogin("/login").userParameter("email").user("nobody@cmr.edu").password(PASSWORD))
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());
    }

    @Test
    void loggedInUsersSkipTheLoginPage() throws Exception {
        mvc.perform(get("/login").with(user(priya))).andExpect(redirectedUrl("/student"));
        mvc.perform(get("/login").with(user(admin))).andExpect(redirectedUrl("/admin"));
    }

    /** S5: a form posted without the CSRF token is refused. */
    @Test
    void formsWithoutCsrfTokenAreRefused() throws Exception {
        mvc.perform(post("/register").param("name", "Ravi")).andExpect(status().isForbidden());
        mvc.perform(post("/login").param("email", "priya@cmr.edu").param("password", PASSWORD))
                .andExpect(status().isForbidden());
    }

    /** S7: logout is a POST with a CSRF token. */
    @Test
    void logoutWorksWithPostAndToken() throws Exception {
        mvc.perform(post("/logout").with(user(priya)).with(csrf()))
                .andExpect(redirectedUrl("/login?logout"))
                .andExpect(unauthenticated());
    }

    /** S1: the stored password is a BCrypt hash, never the password itself. */
    @Test
    void passwordsAreStoredAsBcryptHashes() {
        AppUser stored = users.findByEmail("priya@cmr.edu").orElseThrow();
        org.assertj.core.api.Assertions.assertThat(stored.getPasswordHash())
                .startsWith("{bcrypt}$2")
                .doesNotContain(PASSWORD);
    }
}
