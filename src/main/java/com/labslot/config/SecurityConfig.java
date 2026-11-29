package com.labslot.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AccountStatusUserDetailsChecker;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import com.labslot.security.AppUserDetailsService;
import com.labslot.security.LoginFailureHandler;
import com.labslot.security.RoleBasedSuccessHandler;

/**
 * The guard at the door. Every request passes through these rules before any controller runs.
 * See .planning/05-routes-and-roles.md and .planning/07-security.md.
 */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, RoleBasedSuccessHandler successHandler,
            LoginFailureHandler failureHandler) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/login", "/register", "/register/college",
                        "/css/**", "/webjars/**", "/error").permitAll()
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .requestMatchers("/college/**").hasRole("COLLEGE")
                .anyRequest().hasRole("STUDENT"))
            .formLogin(form -> form
                .loginPage("/login")
                .usernameParameter("email")
                .successHandler(successHandler)
                .failureHandler(failureHandler)
                .permitAll())
            .logout(logout -> logout
                .logoutSuccessUrl("/login?logout")
                .permitAll());
        // CSRF protection (S5) and a new session id at login (S6) are on by default.
        // Logout only accepts POST because CSRF is on (S7).
        return http.build();
    }

    /**
     * Normally Spring checks "is the account enabled?" before the password, which would tell anyone
     * typing a random password that a pending college's email exists. Here the check runs only after
     * the password is correct, so the "waiting for approval" message reaches only the owner (S12, D-25).
     */
    @Bean
    DaoAuthenticationProvider authenticationProvider(AppUserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        provider.setPreAuthenticationChecks(user -> { });
        provider.setPostAuthenticationChecks(new AccountStatusUserDetailsChecker());
        return provider;
    }

    /**
     * Stores passwords as "{bcrypt}$2a$10$..." (S1). The {bcrypt} prefix lets us switch
     * to a stronger algorithm later without breaking existing accounts.
     */
    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }
}
