package com.labslot.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import com.labslot.domain.AppUser;
import com.labslot.domain.College;
import com.labslot.domain.CollegeStatus;
import com.labslot.domain.Lab;
import com.labslot.domain.Role;
import com.labslot.domain.Slot;
import com.labslot.repository.AppUserRepository;
import com.labslot.repository.CollegeRepository;
import com.labslot.repository.LabRepository;
import com.labslot.repository.SlotRepository;
import com.labslot.security.AppUserDetails;

/**
 * Phase 9: college registration, approval by the main admin, login rules for college accounts,
 * students seeing only active colleges (R12), and access between the three roles.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CollegeAccountsTest {

    private static final String PASSWORD = "college-pass-2026";

    @Autowired private MockMvc mvc;
    @Autowired private CollegeRepository colleges;
    @Autowired private AppUserRepository users;
    @Autowired private LabRepository labs;
    @Autowired private SlotRepository slots;
    @Autowired private PasswordEncoder passwordEncoder;

    private College cmr;
    private College eit;
    private AppUserDetails admin;
    private AppUserDetails priya;

    @BeforeEach
    void setUp() {
        List<College> all = colleges.findAllByOrderByNameAsc();
        cmr = all.get(0);
        eit = all.get(1);
        admin = new AppUserDetails(users.save(AppUser.admin("Admin", "admin@labslot.local", "{bcrypt}x")));
        priya = new AppUserDetails(users.save(AppUser.student("Priya Sharma", "priya@cmr.edu", "{bcrypt}x", cmr)));
    }

    private MockHttpServletRequestBuilder collegeForm(Map<String, String> overrides) {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("collegeName", "Vardhaman College");
        fields.put("location", "Hyderabad");
        fields.put("contactName", "Anita Rao");
        fields.put("email", "Labs@Vardhaman.edu");
        fields.put("password", PASSWORD);
        fields.put("confirmPassword", PASSWORD);
        fields.putAll(overrides);
        MockHttpServletRequestBuilder request = post("/register/college").with(csrf());
        fields.forEach(request::param);
        return request;
    }

    private College registerVardhaman() throws Exception {
        mvc.perform(collegeForm(Map.of())).andExpect(redirectedUrl("/login"));
        return colleges.findByStatusOrderByNameAsc(CollegeStatus.PENDING).get(0);
    }

    // ---------- registration ----------

    @Test
    void registeringCreatesAPendingCollegeAndItsAccount() throws Exception {
        mvc.perform(collegeForm(Map.of()))
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attribute("message", containsString("waiting for the main admin")));

        College vardhaman = colleges.findByStatusOrderByNameAsc(CollegeStatus.PENDING).get(0);
        assertThat(vardhaman.getName()).isEqualTo("Vardhaman College");
        AppUser account = users.findByEmail("labs@vardhaman.edu").orElseThrow();
        assertThat(account.getRole()).isEqualTo(Role.COLLEGE);
        assertThat(account.getHomeCollege().getId()).isEqualTo(vardhaman.getId());
        assertThat(passwordEncoder.matches(PASSWORD, account.getPasswordHash())).isTrue();
    }

    @Test
    void collegeNamesAndEmailsMustBeNew() throws Exception {
        mvc.perform(collegeForm(Map.of("collegeName", "cmr engineering college")))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrorCode("form", "collegeName", "rule"));
        mvc.perform(collegeForm(Map.of("email", "priya@cmr.edu")))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrorCode("form", "email", "taken"));
        mvc.perform(post("/register/college").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "collegeName", "location", "contactName", "email", "password"));
    }

    @Test
    void registrationPagesLinkToEachOther() throws Exception {
        mvc.perform(get("/login")).andExpect(content().string(containsString("Register your college")));
        mvc.perform(get("/register/college")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Create a student account")));
    }

    // ---------- login ----------

    /** With the right password, a pending college is told it's waiting. With a wrong one, nothing is revealed (S12). */
    @Test
    void pendingCollegeCannotLogInButOnlyTheOwnerLearnsWhy() throws Exception {
        registerVardhaman();

        mvc.perform(formLogin("/login").userParameter("email").user("labs@vardhaman.edu").password(PASSWORD))
                .andExpect(redirectedUrl("/login?inactive"))
                .andExpect(unauthenticated());
        mvc.perform(formLogin("/login").userParameter("email").user("labs@vardhaman.edu").password("wrong-password"))
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());
    }

    @Test
    void approvedCollegeLogsInToItsDashboard() throws Exception {
        College vardhaman = registerVardhaman();

        mvc.perform(post("/admin/colleges/{id}/approve", vardhaman.getId()).with(user(admin)).with(csrf()))
                .andExpect(flash().attribute("message", containsString("approved")));

        mvc.perform(formLogin("/login").userParameter("email").user("labs@vardhaman.edu").password(PASSWORD))
                .andExpect(redirectedUrl("/college"))
                .andExpect(authenticated().withRoles("COLLEGE"));

        AppUserDetails account = new AppUserDetails(users.findByEmail("labs@vardhaman.edu").orElseThrow());
        mvc.perform(get("/college").with(user(account)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Vardhaman College")))
                .andExpect(content().string(containsString(">COLLEGE<")));
    }

    @Test
    void aSuspendedCollegesSessionStopsWorking() throws Exception {
        College vardhaman = registerVardhaman();
        vardhaman.approve();
        AppUserDetails account = new AppUserDetails(users.findByEmail("labs@vardhaman.edu").orElseThrow());

        vardhaman.suspend();

        mvc.perform(get("/college").with(user(account)))
                .andExpect(status().isForbidden())
                .andExpect(content().string(containsString("t active right now")));
    }

    // ---------- roles ----------

    @Test
    void eachRoleStaysInItsOwnArea() throws Exception {
        College vardhaman = registerVardhaman();
        vardhaman.approve();
        AppUserDetails account = new AppUserDetails(users.findByEmail("labs@vardhaman.edu").orElseThrow());

        mvc.perform(get("/admin/bookings").with(user(account))).andExpect(status().isForbidden());
        mvc.perform(get("/student").with(user(account))).andExpect(status().isForbidden());
        mvc.perform(get("/colleges").with(user(account))).andExpect(status().isForbidden());
        mvc.perform(get("/college").with(user(priya))).andExpect(status().isForbidden());
        mvc.perform(get("/college").with(user(admin))).andExpect(status().isForbidden());
        mvc.perform(get("/college")).andExpect(redirectedUrl("http://localhost/login"));
    }

    // ---------- main admin ----------

    @Test
    void adminSeesPendingCollegesFirstWithACountInTheNavbar() throws Exception {
        registerVardhaman();

        mvc.perform(get("/admin/colleges").with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(model().attribute("filter", "PENDING"))
                .andExpect(content().string(containsString("Vardhaman College")))
                .andExpect(content().string(containsString("labs@vardhaman.edu")))
                .andExpect(content().string(containsString("title=\"1 waiting for approval\"")));
    }

    @Test
    void adminCanRejectAndIsToldWhenAMoveIsNotAllowed() throws Exception {
        College vardhaman = registerVardhaman();

        mvc.perform(post("/admin/colleges/{id}/suspend", vardhaman.getId()).with(user(admin)).with(csrf()))
                .andExpect(flash().attribute("error", containsString("is pending, so it can't be suspended")));

        mvc.perform(post("/admin/colleges/{id}/reject", vardhaman.getId()).param("status", "PENDING")
                        .with(user(admin)).with(csrf()))
                .andExpect(redirectedUrl("/admin/colleges?status=PENDING"))
                .andExpect(flash().attribute("message", containsString("rejected")));
        assertThat(colleges.findById(vardhaman.getId()).orElseThrow().getStatus()).isEqualTo(CollegeStatus.REJECTED);
    }

    @Test
    void onlyTheMainAdminCanChangeACollegesStatus() throws Exception {
        College vardhaman = registerVardhaman();

        mvc.perform(post("/admin/colleges/{id}/approve", vardhaman.getId()).with(user(priya)).with(csrf()))
                .andExpect(status().isForbidden());
        assertThat(colleges.findById(vardhaman.getId()).orElseThrow().getStatus()).isEqualTo(CollegeStatus.PENDING);
    }

    // ---------- R12: students only see active colleges ----------

    @Test
    void studentsCannotJoinOrSeeACollegeThatIsNotActive() throws Exception {
        College vardhaman = registerVardhaman();

        mvc.perform(get("/register"))
                .andExpect(content().string(not(containsString("Vardhaman College"))));
        mvc.perform(post("/register").with(csrf())
                        .param("name", "Ravi").param("email", "ravi@vardhaman.edu")
                        .param("password", "lab-slot-2026").param("confirmPassword", "lab-slot-2026")
                        .param("collegeId", vardhaman.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrorCode("form", "collegeId", "missing"));

        mvc.perform(get("/colleges").with(user(priya)))
                .andExpect(content().string(not(containsString("Vardhaman College"))));
        mvc.perform(get("/colleges/{id}/labs", vardhaman.getId()).with(user(priya)))
                .andExpect(status().isNotFound());
    }

    @Test
    void suspendingACollegeHidesItsLabsAndStopsBookings() throws Exception {
        Lab lab = labs.save(new Lab(eit, "Physics Lab", 30));
        Slot slot = slots.save(new Slot(lab, LocalDate.of(2030, 12, 6), LocalTime.of(10, 0), LocalTime.of(12, 0), 30));

        mvc.perform(post("/admin/colleges/{id}/suspend", eit.getId()).with(user(admin)).with(csrf()))
                .andExpect(flash().attribute("message", containsString("suspended")));

        mvc.perform(get("/colleges").with(user(priya)))
                .andExpect(content().string(not(containsString("Example Institute of Technology</h2>"))));
        mvc.perform(get("/labs/{id}/slots", lab.getId()).with(user(priya)))
                .andExpect(status().isNotFound());
        mvc.perform(post("/slots/{id}/book", slot.getId()).param("labId", lab.getId().toString())
                        .with(user(priya)).with(csrf()))
                .andExpect(flash().attribute("error", containsString("taking bookings")));
        assertThat(slots.findById(slot.getId()).orElseThrow().getAvailableSeats()).isEqualTo(30);

        mvc.perform(post("/admin/colleges/{id}/reactivate", eit.getId()).with(user(admin)).with(csrf()));
        mvc.perform(get("/labs/{id}/slots", lab.getId()).with(user(priya))).andExpect(status().isOk());
    }
}
