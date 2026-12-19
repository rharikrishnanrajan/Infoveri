package com.legaldms.dmsbackend.config;

import com.legaldms.dmsbackend.service.UserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Creates the first ACTIVE ADMIN account when the database has no users and
 * bootstrap credentials are configured. It is a no-op once any user exists.
 */
@Component
@ConditionalOnProperty(prefix = "app.bootstrap", name = "enabled", havingValue = "true", matchIfMissing = true)
public class AdminBootstrap implements ApplicationRunner {

    private final UserService userService;
    private final String adminEmail;
    private final String adminPassword;

    public AdminBootstrap(UserService userService,
                          @Value("${app.bootstrap.admin-email:}") String adminEmail,
                          @Value("${app.bootstrap.admin-password:}") String adminPassword) {
        this.userService = userService;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        userService.createAdminIfNotExists(adminEmail, adminPassword);
    }
}
