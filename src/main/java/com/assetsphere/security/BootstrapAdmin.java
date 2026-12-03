package com.assetsphere.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class BootstrapAdmin implements CommandLineRunner {

    private final UserRepository users;

    private final PasswordEncoder encoder;
    @Value("${assetsphere.bootstrap.username:admin}")
    String username;
    @Value("${assetsphere.bootstrap.password:ChangeMe123!}")
    String password;
    @Value("${assetsphere.bootstrap.email:admin@assetsphere.local}")
    String email;

    public BootstrapAdmin(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    public void run(String... args) {
        if (!users.existsByUsername(username)) users.save(new UserAccount(username,
            email,
            encoder.encode(password),
            Set.of("SUPER_ADMIN", "IT_ADMIN", "ASSET_MANAGER", "IT_SUPPORT", "FINANCE_ADMIN")));
    }
}
