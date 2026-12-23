
package com.amit.supportagent.service.auth;

import com.amit.supportagent.dto.auth.LoginRequest;
import com.amit.supportagent.dto.auth.LoginResponse;
import com.amit.supportagent.entity.User;
import com.amit.supportagent.repository.UserRepository;
import com.amit.supportagent.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.stream.Collectors;

@Service
public class LoginService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final JwtService jwtService;

    public LoginService(
            AuthenticationManager authenticationManager,
            UserRepository userRepository,
            JwtService jwtService) {

        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.jwtService = jwtService;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {

        // Step 1: Authenticate email and password.
        Authentication authentication =
                authenticationManager.authenticate(
                        new UsernamePasswordAuthenticationToken(
                                request.getEmail(),
                                request.getPassword()
                        )
                );

        // Step 2: Retrieve the authenticated user.
        User user = userRepository.findByEmail(
                authentication.getName()
        ).orElseThrow(() ->
                new IllegalStateException("Authenticated user not found")
        );

        // Step 3: Generate JWT containing user ID and roles.
        String token = jwtService.generateToken(user);

        // Step 4: Extract roles for the response.
        Set<String> roles = user.getRoles()
                .stream()
                .map(role -> role.getName())
                .collect(Collectors.toSet());

        // Step 5: Return login response.
        return new LoginResponse(
                token,
                "Bearer",
                user.getId(),
                user.getEmail(),
                roles
        );
    }
}
