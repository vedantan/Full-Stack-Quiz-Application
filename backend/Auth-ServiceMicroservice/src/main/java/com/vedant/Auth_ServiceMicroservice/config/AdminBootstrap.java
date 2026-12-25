package com.vedant.Auth_ServiceMicroservice.config;

import com.vedant.Auth_ServiceMicroservice.Dao.UserRepository;
import com.vedant.Auth_ServiceMicroservice.Entity.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Creating an admin now needs an admin, so the very first one is created here at startup:
 * only when no admin exists yet and both ADMIN_USERNAME and ADMIN_PASSWORD are set
 * (environment variables, or app.bootstrap-admin.* properties). Nothing is hard-coded.
 */
@Component
public class AdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);
    private static final String ADMIN_ROLE = "ROLE_ADMIN";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String username;
    private final String password;

    public AdminBootstrap(UserRepository userRepository,
                          PasswordEncoder passwordEncoder,
                          @Value("${app.bootstrap-admin.username:}") String username,
                          @Value("${app.bootstrap-admin.password:}") String password) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.username = username;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (userRepository.existsByRole(ADMIN_ROLE)) {
            return;
        }
        if (username.isBlank() || password.isBlank()) {
            log.warn("No admin account exists. Set ADMIN_USERNAME and ADMIN_PASSWORD and restart to create the first admin.");
            return;
        }
        if (password.length() < 8) {
            log.warn("ADMIN_PASSWORD must be at least 8 characters; first admin not created.");
            return;
        }

        User admin = userRepository.findByUsername(username).orElseGet(User::new);
        admin.setUsername(username);
        admin.setPassword(passwordEncoder.encode(password));
        admin.setRole(ADMIN_ROLE);
        userRepository.save(admin);
        log.info("Created first admin account '{}'.", username);
    }
}
