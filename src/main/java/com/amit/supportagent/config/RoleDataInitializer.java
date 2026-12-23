
package com.amit.supportagent.config;

import com.amit.supportagent.entity.Role;
import com.amit.supportagent.repository.RoleRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.annotation.Transactional;

@Configuration
public class RoleDataInitializer {

    @Bean
    ApplicationRunner initializeRoles(RoleRepository roleRepository) {

        return args -> {
            createRoleIfNotExists(roleRepository, "ROLE_CUSTOMER");
            createRoleIfNotExists(roleRepository, "ROLE_ADMIN");
        };
    }

    @Transactional
    public void createRoleIfNotExists(
            RoleRepository roleRepository,
            String roleName) {

        if (roleRepository.findByName(roleName).isEmpty()) {

            Role role = new Role();
            role.setName(roleName);

            roleRepository.save(role);
        }
    }
}
