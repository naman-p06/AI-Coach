package com.AI.Coach.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.RequiredArgsConstructor;

@AllArgsConstructor
@Data
public class AuthResponse {
    private String token;
    private String email;
    private String name;
}
