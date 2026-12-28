package com.amit.supportagent.config;

import com.amit.supportagent.entity.Role;
import com.amit.supportagent.entity.User;
import com.amit.supportagent.repository.RoleRepository;
import com.amit.supportagent.repository.UserRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

@Configuration
public class AdminDataInitializer {

    @Bean
    @Transactional
    public ApplicationRunner initializeAdmin(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder) {

        return args -> {
            String email = "admin@example.com";

            if (userRepository.existsByEmail(email)) {
                return;
            }

            Role adminRole = roleRepository.findByName("ROLE_ADMIN")
                    .orElseThrow(() ->
                            new IllegalStateException("Admin role not found"));

            User admin = new User();
            admin.setEmail(email);
            admin.setPasswordHash(
                    passwordEncoder.encode("Admin@123")
            );
            admin.getRoles().add(adminRole);

            userRepository.save(admin);
        };
    }
}