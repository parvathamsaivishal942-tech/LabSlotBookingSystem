package com.labslot.config;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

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

/**
 * Local development only (profile "dev"). Runs once at startup and is safe to run again:
 * it only adds what is missing.
 * <ul>
 *   <li>Creates the admin account from LABSLOT_ADMIN_EMAIL and LABSLOT_ADMIN_PASSWORD (D-11, D-16).</li>
 *   <li>If there are no labs yet, adds sample labs and slots for the next five days.</li>
 * </ul>
 * Passwords are never logged.
 */
@Component
@Profile("dev")
public class DevDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DevDataSeeder.class);

    private final AppUserRepository users;
    private final CollegeRepository colleges;
    private final LabRepository labs;
    private final SlotRepository slots;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final String adminEmail;
    private final String adminPassword;
    private final String collegePassword;

    public DevDataSeeder(AppUserRepository users, CollegeRepository colleges, LabRepository labs,
            SlotRepository slots, PasswordEncoder passwordEncoder, Clock clock,
            @Value("${LABSLOT_ADMIN_EMAIL:}") String adminEmail,
            @Value("${LABSLOT_ADMIN_PASSWORD:}") String adminPassword,
            @Value("${LABSLOT_COLLEGE_PASSWORD:}") String collegePassword) {
        this.collegePassword = collegePassword;
        this.users = users;
        this.colleges = colleges;
        this.labs = labs;
        this.slots = slots;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedAdmin();
        seedLabsAndSlots();
        seedCollegeAccounts();
    }

    /**
     * One COLLEGE account per active college, for example labs@cmr.local for "CMR Engineering College".
     * Uses LABSLOT_COLLEGE_PASSWORD; skipped if that isn't set or any college account already exists.
     */
    private void seedCollegeAccounts() {
        if (users.existsByRole(Role.COLLEGE)) {
            return;
        }
        if (!StringUtils.hasText(collegePassword)) {
            log.info("No sample college accounts created. Set LABSLOT_COLLEGE_PASSWORD and restart to create them.");
            return;
        }
        String hash = passwordEncoder.encode(collegePassword);
        for (College college : colleges.findByStatusOrderByNameAsc(CollegeStatus.ACTIVE)) {
            String slug = college.getName().split("\\s+")[0].toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
            String email = "labs@" + slug + ".local";
            if (!users.existsByEmail(email)) {
                users.save(AppUser.collegeAccount("Lab Coordinator", email, hash, college));
                log.info("Created college account {} for {}", email, college.getName());
            }
        }
    }

    private void seedAdmin() {
        if (users.existsByRole(Role.ADMIN)) {
            return;
        }
        if (!StringUtils.hasText(adminEmail) || !StringUtils.hasText(adminPassword)) {
            log.warn("No admin account exists. Set LABSLOT_ADMIN_EMAIL and LABSLOT_ADMIN_PASSWORD and restart to create one.");
            return;
        }
        users.save(AppUser.admin("Admin", adminEmail, passwordEncoder.encode(adminPassword)));
        log.info("Created admin account {}", AppUser.normaliseEmail(adminEmail));
    }

    private void seedLabsAndSlots() {
        if (labs.count() > 0) {
            return;
        }
        List<College> all = colleges.findAllByOrderByNameAsc();
        if (all.size() < 2) {
            return;
        }
        College cmr = all.get(0);
        College eit = all.get(1);

        List<Lab> sampleLabs = labs.saveAll(List.of(
                new Lab(cmr, "Computer Lab", 40),
                new Lab(cmr, "Physics Lab", 30),
                new Lab(eit, "Chemistry Lab", 24),
                new Lab(eit, "Electronics Lab", 20),
                new Lab(eit, "Physics Lab", 30)));

        LocalDate today = LocalDate.now(clock);
        int created = 0;
        for (Lab lab : sampleLabs) {
            for (int day = 1; day <= 5; day++) {
                LocalDate date = today.plusDays(day);
                slots.save(new Slot(lab, date, LocalTime.of(10, 0), LocalTime.of(12, 0), lab.getCapacity()));
                slots.save(new Slot(lab, date, LocalTime.of(14, 0), LocalTime.of(16, 0), lab.getCapacity()));
                created += 2;
            }
        }
        log.info("Added {} sample labs and {} sample slots", sampleLabs.size(), created);
    }
}
