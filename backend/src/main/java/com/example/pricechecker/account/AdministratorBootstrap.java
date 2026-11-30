package com.example.pricechecker.account;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AdministratorBootstrap {
    @Bean
    ApplicationRunner provisionAdministrator(
            AccountService accountService,
            @Value("${app.bootstrap-admin.email}") String email,
            @Value("${app.bootstrap-admin.password}") String password
    ) {
        return arguments -> {
            if (email.isBlank() != password.isBlank()) {
                throw new IllegalStateException(
                        "Set both APP_BOOTSTRAP_ADMIN_EMAIL and APP_BOOTSTRAP_ADMIN_PASSWORD.");
            }
            if (!email.isBlank()) {
                accountService.ensureBootstrapAdministrator(email, password);
            }
        };
    }
}
