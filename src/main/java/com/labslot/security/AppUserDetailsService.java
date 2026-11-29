package com.labslot.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.labslot.domain.AppUser;
import com.labslot.repository.AppUserRepository;

/** Spring Security asks this class "who has this email?" when someone logs in. */
@Service
public class AppUserDetailsService implements UserDetailsService {

    private final AppUserRepository users;

    public AppUserDetailsService(AppUserRepository users) {
        this.users = users;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) {
        return users.findByEmail(AppUser.normaliseEmail(email))
                .map(AppUserDetails::new)
                // The login page only ever says "wrong email or password", so this message is never shown (S12).
                .orElseThrow(() -> new UsernameNotFoundException("No account for this email"));
    }
}
