package com.worldcupticket.ms_users.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.worldcupticket.ms_users.domain.User;
import com.worldcupticket.ms_users.enums.UserType;
import com.worldcupticket.ms_users.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class AdminSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${ADMIN_EMAIL:}")
    private String adminEmail;

    @Value("${ADMIN_PASSWORD:}")
    private String adminPassword;

    @Override
    public void run(String... args) {
        if (adminEmail == null || adminEmail.isBlank() || adminPassword == null || adminPassword.isBlank()) {
            return;
        }

        User user = userRepository.findByEmail(adminEmail).orElseGet(User::new);
        user.setName("Admin");
        user.setLastName("WorldCupTicket");
        user.setEmail(adminEmail);
        user.setUserType(UserType.ROLE_ADMIN);
        user.setPassword(passwordEncoder.encode(adminPassword));
        userRepository.save(user);
    }
}
