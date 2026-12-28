package com.thaniga.loans.users;

import java.math.BigDecimal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Creates the first loan officer when the application starts. */
@Component
public class OfficerSetup implements ApplicationRunner {

    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final String email;
    private final String password;

    public OfficerSetup(UserRepository users, PasswordEncoder passwords,
                        @Value("${app.officer-email}") String email,
                        @Value("${app.officer-password}") String password) {
        this.users = users;
        this.passwords = passwords;
        this.email = UserService.normalise(email);
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!users.existsByEmail(email)) {
            users.save(new User("Loan Officer", email, passwords.encode(password), Role.OFFICER, BigDecimal.ZERO));
        }
    }

    @Configuration
    static class PasswordConfig {
        @Bean
        PasswordEncoder passwordEncoder() {
            return new BCryptPasswordEncoder();
        }
    }
}
