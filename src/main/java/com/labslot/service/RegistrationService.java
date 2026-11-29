package com.labslot.service;

import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.labslot.domain.AppUser;
import com.labslot.domain.College;
import com.labslot.domain.CollegeStatus;
import com.labslot.dto.CollegeRegisterForm;
import com.labslot.dto.RegisterForm;
import com.labslot.exception.EmailAlreadyRegisteredException;
import com.labslot.exception.FieldRuleException;
import com.labslot.exception.NotFoundException;
import com.labslot.repository.AppUserRepository;
import com.labslot.repository.CollegeRepository;

@Service
public class RegistrationService {

    private final AppUserRepository users;
    private final CollegeRepository colleges;
    private final PasswordEncoder passwordEncoder;

    public RegistrationService(AppUserRepository users, CollegeRepository colleges, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.colleges = colleges;
        this.passwordEncoder = passwordEncoder;
    }

    /** Colleges a student can choose as their home college (R12). */
    @Transactional(readOnly = true)
    public List<College> collegesStudentsCanJoin() {
        return colleges.findByStatusOrderByNameAsc(CollegeStatus.ACTIVE);
    }

    /**
     * Creates a STUDENT account. The password is stored only as a BCrypt hash (S1).
     * Admin accounts can't be created here (S11), and only ACTIVE colleges can be chosen (R12).
     */
    @Transactional
    public AppUser registerStudent(RegisterForm form) {
        String email = AppUser.normaliseEmail(form.getEmail());
        if (users.existsByEmail(email)) {
            throw new EmailAlreadyRegisteredException();
        }
        College homeCollege = colleges.findById(form.getCollegeId())
                .filter(College::isActive)
                .orElseThrow(() -> new NotFoundException("That college isn't available. Choose one from the list."));

        String hash = passwordEncoder.encode(form.getPassword());
        return users.save(AppUser.student(form.getName(), email, hash, homeCollege));
    }

    /**
     * Creates a PENDING college and its COLLEGE account (D-23, D-25).
     * Neither is usable until the main admin approves the college.
     */
    @Transactional
    public AppUser registerCollege(CollegeRegisterForm form) {
        String email = AppUser.normaliseEmail(form.getEmail());
        if (users.existsByEmail(email)) {
            throw new EmailAlreadyRegisteredException();
        }
        if (colleges.existsByNameIgnoreCase(form.getCollegeName().trim())) {
            throw new FieldRuleException("collegeName",
                    "A college with this name is already registered. If it's yours, contact the main admin.");
        }
        College college = colleges.save(College.pending(form.getCollegeName(), form.getLocation()));
        String hash = passwordEncoder.encode(form.getPassword());
        return users.save(AppUser.collegeAccount(form.getContactName(), email, hash, college));
    }
}
