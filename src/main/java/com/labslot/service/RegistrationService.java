package com.labslot.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.labslot.domain.AppUser;
import com.labslot.domain.College;
import com.labslot.dto.RegisterForm;
import com.labslot.exception.EmailAlreadyRegisteredException;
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

    /**
     * Creates a STUDENT account. The password is stored only as a BCrypt hash (S1).
     * Admin accounts can't be created here (S11).
     */
    @Transactional
    public AppUser registerStudent(RegisterForm form) {
        String email = AppUser.normaliseEmail(form.getEmail());
        if (users.existsByEmail(email)) {
            throw new EmailAlreadyRegisteredException();
        }
        College homeCollege = colleges.findById(form.getCollegeId())
                .orElseThrow(() -> new NotFoundException("That college doesn't exist. Choose one from the list."));

        String hash = passwordEncoder.encode(form.getPassword());
        return users.save(AppUser.student(form.getName(), email, hash, homeCollege));
    }
}
