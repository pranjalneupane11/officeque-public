
package edu.ysu.officeque.service;

import edu.ysu.officeque.domain.Role;
import edu.ysu.officeque.domain.UserAccount;
import edu.ysu.officeque.repository.UserAccountRepository;
import edu.ysu.officeque.policy.PasswordPolicy;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Component
@Profile("production")
public class ProductionAccountInitializer
        implements CommandLineRunner {

    private final UserAccountRepository users;
    private final PasswordEncoder encoder;

    @Value("${OFFICEQUE_ADMIN_EMAIL:}")
    private String adminEmail;

    @Value("${OFFICEQUE_ADMIN_PASSWORD:}")
    private String adminPassword;

    public ProductionAccountInitializer(
            UserAccountRepository users,
            PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @Override
    @Transactional
    public void run(String... args) {

        if (users.countByRole(Role.ADMIN) > 0) {
            return;
        }

        if (users.count() > 0) {
            throw new IllegalStateException(
                "Administrator initialization requires a fresh database."
            );
        }

        String email = adminEmail.trim()
                .toLowerCase(Locale.ROOT);

        if (email.isBlank() || !email.contains("@")
                || email.length() > 160) {
            throw new IllegalStateException(
                "A valid administrator email is required."
            );
        }

        if (adminPassword.length() < 16
                || adminPassword.getBytes(
                    StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException(
                "A strong administrator password is required."
            );
        }

        new PasswordPolicy().validate(adminPassword, email);

        users.save(new UserAccount(
            email,
            encoder.encode(adminPassword),
            "OfficeQue Administrator",
            Role.ADMIN,
            null
        ));
    }
}
