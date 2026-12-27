package com.clienthub.config;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * First layer of protection: which role may open which address.
 * Controllers repeat the role with @PreAuthorize, and services check who owns the record.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    /** Remembers who is logged in. SessionService uses it to log people out. */
    @Bean
    public SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, SessionRegistry sessions) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                // JSP pages are reached by an internal FORWARD, and error pages by ERROR
                .dispatcherTypeMatchers(DispatcherType.FORWARD, DispatcherType.ERROR).permitAll()
                .requestMatchers("/assets/**", "/login", "/error").permitAll()
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .requestMatchers("/dashboard", "/timesheets/review/**").hasRole("MANAGER")
                .requestMatchers("/tickets/**").hasAnyRole("CLIENT", "ENGINEER", "MANAGER")
                .requestMatchers("/projects/**").hasAnyRole("ENGINEER", "MANAGER")
                .requestMatchers("/timesheets/**").hasRole("ENGINEER")
                .requestMatchers("/invoices/**").hasAnyRole("CLIENT", "MANAGER")
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")
                .usernameParameter("email")
                .defaultSuccessUrl("/")
                .failureUrl("/login?error"))
            // -1 allows any number of logins per person
            .sessionManagement(session -> session
                .maximumSessions(-1)
                .sessionRegistry(sessions)
                .expiredUrl("/login?expired"))
            .logout(logout -> logout.logoutSuccessUrl("/login?logout"))
            .exceptionHandling(errors -> errors.accessDeniedPage("/error"));
        return http.build();
    }
}
