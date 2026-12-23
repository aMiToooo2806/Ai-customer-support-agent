
package com.amit.supportagent.service.auth;

import com.amit.supportagent.dto.auth.RegisterRequest;
import com.amit.supportagent.dto.auth.RegisterResponse;
import com.amit.supportagent.entity.Customer;
import com.amit.supportagent.entity.Role;
import com.amit.supportagent.entity.User;
import com.amit.supportagent.exception.EmailAlreadyRegisteredException;
import com.amit.supportagent.repository.CustomerRepository;
import com.amit.supportagent.repository.RoleRepository;
import com.amit.supportagent.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerRegistrationService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;

    public CustomerRegistrationService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            CustomerRepository customerRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.customerRepository = customerRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public RegisterResponse registerCustomer(RegisterRequest request) {

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new EmailAlreadyRegisteredException(
                    "Email is already registered");
        }

        Role customerRole = roleRepository
                .findByName("ROLE_CUSTOMER")
                .orElseThrow(() -> new IllegalStateException(
                        "Customer role not initialized"));

        User user = new User();
        user.setEmail(request.getEmail());
        user.setPasswordHash(
                passwordEncoder.encode(request.getPassword()));
        user.setEnabled(true);
        user.getRoles().add(customerRole);

        User savedUser = userRepository.save(user);

        Customer customer = new Customer();
        customer.setUser(savedUser);
        customer.setFirstName(request.getFirstName());
        customer.setLastName(request.getLastName());
        customer.setPhone(request.getPhone());

        Customer savedCustomer = customerRepository.save(customer);

        return new RegisterResponse(
                savedUser.getId(),
                savedCustomer.getId(),
                savedUser.getEmail(),
                "Customer registered successfully"
        );
    }
}
