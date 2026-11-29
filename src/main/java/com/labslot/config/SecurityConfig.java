package com.labslot.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import com.labslot.security.RoleBasedSuccessHandler;

/**
 * The guard at the door. Every request passes through these rules before any controller runs.
 * See .planning/05-routes-and-roles.md and .planning/07-security.md.
 */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, RoleBasedSuccessHandler successHandler)
            throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/login", "/register", "/css/**", "/webjars/**", "/error").permitAll()
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .anyRequest().hasRole("STUDENT"))
            .formLogin(form -> form
                .loginPage("/login")
                .usernameParameter("email")
                .successHandler(successHandler)
                .failureUrl("/login?error")
                .permitAll())
            .logout(logout -> logout
                .logoutSuccessUrl("/login?logout")
                .permitAll());
        // CSRF protection (S5) and a new session id at login (S6) are on by default.
        // Logout only accepts POST because CSRF is on (S7).
        return http.build();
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
