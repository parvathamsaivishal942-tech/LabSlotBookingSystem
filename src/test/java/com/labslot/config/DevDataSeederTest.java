package com.labslot.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import com.labslot.domain.AppUser;
import com.labslot.domain.Role;
import com.labslot.repository.AppUserRepository;
import com.labslot.repository.LabRepository;
import com.labslot.repository.SlotRepository;

/**
 * The dev seeder (D-11) creates the admin from environment settings plus sample labs and slots,
 * and running it again adds nothing. It uses its own in-memory database so its data doesn't
 * leak into other test classes.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:seedertest;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "LABSLOT_ADMIN_EMAIL=Admin@LabSlot.local",
        "LABSLOT_ADMIN_PASSWORD=seeded-admin-password"
})
@ActiveProfiles({"test", "dev"})
class DevDataSeederTest {

    @Autowired private DevDataSeeder seeder;
    @Autowired private AppUserRepository users;
    @Autowired private LabRepository labs;
    @Autowired private SlotRepository slots;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void seedsTheAdminAndSampleDataOnceOnly() {
        AppUser admin = users.findByEmail("admin@labslot.local").orElseThrow();
        assertThat(admin.getRole()).isEqualTo(Role.ADMIN);
        assertThat(passwordEncoder.matches("seeded-admin-password", admin.getPasswordHash())).isTrue();
        assertThat(labs.count()).isEqualTo(5);
        assertThat(slots.count()).isEqualTo(50);

        seeder.run(new DefaultApplicationArguments());

        assertThat(users.count()).isEqualTo(1);
        assertThat(labs.count()).isEqualTo(5);
        assertThat(slots.count()).isEqualTo(50);
    }
}
