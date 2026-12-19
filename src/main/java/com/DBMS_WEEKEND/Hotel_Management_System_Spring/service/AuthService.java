package com.DBMS_WEEKEND.Hotel_Management_System_Spring.service;

import com.DBMS_WEEKEND.Hotel_Management_System_Spring.dto.AuthDtos.AuthResponse;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.dto.AuthDtos.LoginRequest;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.dto.AuthDtos.RegisterRequest;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.model.Guest;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.model.User;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.exception.BadRequestException;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.repository.GuestRepository;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.repository.UserRepository;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final GuestRepository guestRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final EmailVerificationService emailVerificationService;

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String normalizedEmail = req.email().trim().toLowerCase();

        if (userRepository.existsByUsername(req.username())) {
            throw new BadRequestException("Username is already taken");
        }
        if (userRepository.existsByEmail(normalizedEmail) || guestRepository.existsByEmail(normalizedEmail)) {
            throw new BadRequestException("Email is already registered");
        }
        if (guestRepository.existsByIdNumber(req.idNumber())) {
            throw new BadRequestException("ID number is already registered");
        }

        emailVerificationService.verifyPin(normalizedEmail, req.pin());

        User user = User.builder()
                .username(req.username())
                .email(normalizedEmail)
                .passwordHash(passwordEncoder.encode(req.password()))
                .role("GUEST")
                .isActive(true)
                .build();
        User savedUser = userRepository.save(user);

        Guest guest = Guest.builder()
                .user(savedUser)
                .fullName(req.fullName())
                .email(normalizedEmail)
                .phone(req.phone())
                .idNumber(req.idNumber())
                .build();
        guestRepository.save(guest);

        String token = jwtUtil.generateToken(savedUser.getUsername(), savedUser.getRole());
        return new AuthResponse(
                token,
                savedUser.getUserId(),
                savedUser.getUsername(),
                guest.getFullName(),
                guest.getPhone(),
                savedUser.getEmail(),
                savedUser.getRole(),
                savedUser.getAvatarUrl()
        );
    }

    public AuthResponse login(LoginRequest req) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.username(), req.password())
        );

        User user = userRepository.findByUsername(req.username())
                .or(() -> userRepository.findByEmail(req.username()))
                .orElseThrow(() -> new BadRequestException("Invalid credentials"));

        var guestOpt = guestRepository.findByUser_UserId(user.getUserId());
        String fullName = guestOpt.map(Guest::getFullName).orElse(user.getUsername());
        String phone = guestOpt.map(Guest::getPhone).orElse("");

        String token = jwtUtil.generateToken(user.getUsername(), user.getRole());
        return new AuthResponse(
                token,
                user.getUserId(),
                user.getUsername(),
                fullName,
                phone,
                user.getEmail(),
                user.getRole(),
                user.getAvatarUrl()
        );
    }
}
