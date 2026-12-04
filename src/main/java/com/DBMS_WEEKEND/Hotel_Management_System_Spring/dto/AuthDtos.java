package com.DBMS_WEEKEND.Hotel_Management_System_Spring.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AuthDtos {

    public record SendPinRequest(
            @NotBlank @Email String email
    ) {}

    public record SendPinResponse(
            String message,
            boolean smtpConfigured,
            String devPin
    ) {}

    public record RegisterRequest(
            @NotBlank @Size(min = 3, max = 50) String username,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 6, max = 100) String password,
            @NotBlank String fullName,
            @NotBlank String phone,
            @NotBlank String idNumber,
            @NotBlank @Size(min = 6, max = 6) String pin
    ) {}

    public record LoginRequest(
            @NotBlank String username,
            @NotBlank String password
    ) {}

    public record AuthResponse(
            String token,
            Integer userId,
            String username,
            String fullName,
            String phone,
            String email,
            String role,
            String avatarUrl
    ) {}
}
