package com.labslot.controller;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.Map;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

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
import com.labslot.domain.Role;
import com.labslot.repository.AppUserRepository;
import com.labslot.repository.CollegeRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RegistrationControllerTest {

    @Autowired private MockMvc mvc;
    @Autowired private AppUserRepository users;
    @Autowired private CollegeRepository colleges;
    @Autowired private PasswordEncoder passwordEncoder;

    private Long cmrId;

    @BeforeEach
    void setUp() {
        cmrId = colleges.findAllByOrderByNameAsc().get(0).getId();
    }

    private MockHttpServletRequestBuilder validForm() {
        return formWith(Map.of());
    }

    /** A valid form with some fields replaced. (MockMvc's .param() adds a second value instead of replacing.) */
    private MockHttpServletRequestBuilder formWith(Map<String, String> overrides) {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("name", "Ravi Kumar");
        fields.put("email", "Ravi@CMR.edu");
        fields.put("password", "lab-slot-2026");
        fields.put("confirmPassword", "lab-slot-2026");
        fields.put("collegeId", cmrId.toString());
        fields.putAll(overrides);

        MockHttpServletRequestBuilder request = post("/register").with(csrf());
        fields.forEach(request::param);
        return request;
    }

    @Test
    void validFormCreatesAStudentAndSendsThemToLogin() throws Exception {
        mvc.perform(validForm())
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attributeExists("message"));

        AppUser ravi = users.findByEmail("ravi@cmr.edu").orElseThrow();
        assertThat(ravi.getRole()).isEqualTo(Role.STUDENT);
        assertThat(ravi.getHomeCollege().getId()).isEqualTo(cmrId);
        assertThat(ravi.getPasswordHash()).startsWith("{bcrypt}");
        assertThat(passwordEncoder.matches("lab-slot-2026", ravi.getPasswordHash())).isTrue();
    }

    @Test
    void sameEmailCannotRegisterTwice() throws Exception {
        mvc.perform(validForm()).andExpect(redirectedUrl("/login"));
        long before = users.count();

        mvc.perform(formWith(Map.of("email", "ravi@cmr.edu")))
                .andExpect(status().isOk())
                .andExpect(view().name("public/register"))
                .andExpect(model().attributeHasFieldErrorCode("form", "email", "taken"));
        assertThat(users.count()).isEqualTo(before);
    }

    @Test
    void passwordsMustMatch() throws Exception {
        mvc.perform(formWith(Map.of("confirmPassword", "something-else")))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "passwordConfirmed"));
        assertThat(users.findByEmail("ravi@cmr.edu")).isEmpty();
    }

    @Test
    void passwordNeedsAtLeastEightCharacters() throws Exception {
        mvc.perform(formWith(Map.of("password", "short", "confirmPassword", "short")))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "password"));
    }

    @Test
    void emptyFormShowsAnErrorForEachField() throws Exception {
        mvc.perform(post("/register").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "name", "email", "password", "confirmPassword", "collegeId"));
    }

    @Test
    void unknownCollegeIsRefused() throws Exception {
        mvc.perform(formWith(Map.of("collegeId", "99999")))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrorCode("form", "collegeId", "missing"));
    }

    /** S11: extra fields in the request can't turn a new account into an admin. */
    @Test
    void registeringCannotCreateAnAdmin() throws Exception {
        mvc.perform(formWith(Map.of("role", "ADMIN"))).andExpect(redirectedUrl("/login"));

        assertThat(users.findByEmail("ravi@cmr.edu").orElseThrow().getRole()).isEqualTo(Role.STUDENT);
    }
}
