
package com.amit.supportagent.controller;

import com.amit.supportagent.dto.auth.LoginRequest;
import com.amit.supportagent.dto.auth.LoginResponse;
import com.amit.supportagent.dto.auth.RegisterRequest;
import com.amit.supportagent.dto.auth.RegisterResponse;
import com.amit.supportagent.service.auth.CustomerRegistrationService;
import com.amit.supportagent.service.auth.LoginService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final CustomerRegistrationService registrationService;
    private final LoginService loginService;

    public AuthController(
            CustomerRegistrationService registrationService,
            LoginService loginService) {

        this.registrationService = registrationService;
        this.loginService = loginService;
    }

    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> registerCustomer(
            @Valid @RequestBody RegisterRequest request) {

        RegisterResponse response =
                registrationService.registerCustomer(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request) {

        LoginResponse response = loginService.login(request);

        return ResponseEntity.ok(response);
    }
}
