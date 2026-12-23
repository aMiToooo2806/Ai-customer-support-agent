package com.amit.supportagent.dto.auth;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class RegisterResponse {

    private Long userId;
    private Long customerId;
    private String email;
    private String message;
}
