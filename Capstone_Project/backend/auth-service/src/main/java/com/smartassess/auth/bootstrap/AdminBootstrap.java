package com.smartassess.auth.bootstrap;

import com.smartassess.auth.domain.AccountStatus;
import com.smartassess.auth.domain.Role;
import com.smartassess.auth.domain.User;
import com.smartassess.auth.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class AdminBootstrap implements ApplicationRunner {
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;
    private final String fullName;

    public AdminBootstrap(UserRepository users, PasswordEncoder passwordEncoder,
                          @Value("${APP_BOOTSTRAP_ADMIN_EMAIL:}") String email,
                          @Value("${APP_BOOTSTRAP_ADMIN_PASSWORD:}") String password,
                          @Value("${APP_BOOTSTRAP_ADMIN_FULL_NAME:Platform Administrator}") String fullName) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.email = email;
        this.password = password;
        this.fullName = fullName;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (email.isBlank() || password.isBlank()) return;
        if (users.existsByEmail(email.trim().toLowerCase())) return;
        if (password.length() < 10) throw new IllegalStateException("APP_BOOTSTRAP_ADMIN_PASSWORD must contain at least 10 characters");

        User admin = new User();
        admin.setEmail(email);
        admin.setFullName(fullName);
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setAccountStatus(AccountStatus.ACTIVE);
        admin.setRoles(Set.of(Role.ADMIN));
        users.save(admin);
    }
}
