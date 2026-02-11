package org.example.collegeenrollmentsystem.security;

import java.io.IOException;
import java.util.Collection;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

@Component
public class RoleBasedAuthSuccessHandler implements AuthenticationSuccessHandler {
    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        String target = resolveTargetUrl(authentication.getAuthorities());
        response.sendRedirect(target);
    }

    private String resolveTargetUrl(Collection<? extends GrantedAuthority> authorities) {
        for (GrantedAuthority authority : authorities) {
            String role = authority.getAuthority();
            if ("ROLE_OFFICER".equals(role)) {
                return "/officer/quarters";
            }
            if ("ROLE_STUDENT".equals(role)) {
                return "/student/quarters";
            }
            if ("ROLE_TEACHER".equals(role)) {
                return "/teacher/quarters";
            }
        }
        return "/";
    }
}
