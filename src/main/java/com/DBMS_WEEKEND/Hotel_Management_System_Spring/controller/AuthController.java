package com.DBMS_WEEKEND.Hotel_Management_System_Spring.controller;

import com.DBMS_WEEKEND.Hotel_Management_System_Spring.dto.AuthDtos.AuthResponse;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.dto.AuthDtos.LoginRequest;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.dto.AuthDtos.RegisterRequest;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.dto.AuthDtos.SendPinRequest;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.dto.AuthDtos.SendPinResponse;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.service.AuthService;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.service.EmailVerificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final EmailVerificationService emailVerificationService;

    @PostMapping("/send-pin")
    public ResponseEntity<SendPinResponse> sendPin(@Valid @RequestBody SendPinRequest request) {
        return ResponseEntity.ok(emailVerificationService.sendVerificationPin(request.email()));
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }
}
