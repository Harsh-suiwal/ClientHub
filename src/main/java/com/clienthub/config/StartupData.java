package com.clienthub.config;

import com.clienthub.user.User;
import com.clienthub.user.UserRepository;
import com.clienthub.user.Role;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Runs once at startup: demo data when app.seed=true, or a first administrator from the environment. */
@Component
public class StartupData {

    private static final Logger log = LoggerFactory.getLogger(StartupData.class);

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final DemoData demoData;
    private final boolean seed;
    private final String adminEmail;
    private final String adminPassword;

    public StartupData(UserRepository users, PasswordEncoder passwordEncoder, DemoData demoData,
                       @Value("${app.seed}") boolean seed, @Value("${app.admin.email}") String adminEmail,
                       @Value("${app.admin.password}") String adminPassword) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.demoData = demoData;
        this.seed = seed;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @EventListener(ContextRefreshedEvent.class)
    @Transactional
    public void onStart() {
        if (users.count() > 0) {
            return;
        }
        if (seed) {
            demoData.create();
            log.info("Demo data created. The logins are in README.md");
        } else if (!adminEmail.isBlank() && !adminPassword.isBlank()) {
            users.save(new User(adminEmail.trim().toLowerCase(), passwordEncoder.encode(adminPassword),
                    "Administrator", Role.ADMIN, null));
            log.info("First administrator created");
        }
    }
}
