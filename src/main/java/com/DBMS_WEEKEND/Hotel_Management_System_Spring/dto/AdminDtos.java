package com.DBMS_WEEKEND.Hotel_Management_System_Spring.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public class AdminDtos {

    public record UserSummaryResponse(
            Integer userId,
            String username,
            String email,
            String phone,
            String fullName,
            String role,
            String avatarUrl,
            Boolean isActive,
            LocalDateTime createdAt
    ) {}

    public record StaffResponse(
            Integer staffId,
            Integer userId,
            String username,
            String fullName,
            String position,
            String email,
            String phone,
            String role,
            Boolean isActive
    ) {}

    public record CreateStaffRequest(
            @NotBlank @Size(min = 3, max = 50) String username,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 6, max = 100) String password,
            @NotBlank String fullName,
            @NotBlank String position,
            String phone,
            @NotBlank String role
    ) {}
}
