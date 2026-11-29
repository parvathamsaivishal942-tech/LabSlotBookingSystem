package com.labslot.security;

import java.io.IOException;

import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Wrong email or password: the same generic message as before (S12).
 * Right password but the college isn't active yet: say so, because only the account owner can get here
 * (SecurityConfig checks "enabled" only after the password is verified).
 */
@Component
public class LoginFailureHandler implements AuthenticationFailureHandler {

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
            AuthenticationException exception) throws IOException {
        String target = exception instanceof DisabledException ? "/login?inactive" : "/login?error";
        response.sendRedirect(request.getContextPath() + target);
    }
}
