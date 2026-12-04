package com.DBMS_WEEKEND.Hotel_Management_System_Spring.service;

import com.DBMS_WEEKEND.Hotel_Management_System_Spring.dto.AdminDtos.*;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.exception.BadRequestException;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.exception.ResourceNotFoundException;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.model.Guest;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.model.Staff;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.model.User;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.repository.GuestRepository;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.repository.StaffRepository;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AdminService {

    private static final Set<String> VALID_ROLES = Set.of("ADMIN", "RECEPTIONIST", "GUEST");

    private final UserRepository userRepository;
    private final StaffRepository staffRepository;
    private final GuestRepository guestRepository;
    private final PasswordEncoder passwordEncoder;

    private UserSummaryResponse toUserSummary(User u) {
        String phone = "";
        String fullName = u.getUsername();
        var staffOpt = staffRepository.findAll().stream()
                .filter(s -> s.getUser() != null && u.getUserId().equals(s.getUser().getUserId()))
                .findFirst();
        if (staffOpt.isPresent()) {
            phone = staffOpt.get().getPhone() != null ? staffOpt.get().getPhone() : "";
            fullName = staffOpt.get().getFullName() != null ? staffOpt.get().getFullName() : fullName;
        } else {
            var guestOpt = guestRepository.findByUser_UserId(u.getUserId());
            if (guestOpt.isPresent()) {
                phone = guestOpt.get().getPhone() != null ? guestOpt.get().getPhone() : "";
                fullName = guestOpt.get().getFullName() != null ? guestOpt.get().getFullName() : fullName;
            }
        }
        return new UserSummaryResponse(
                u.getUserId(),
                u.getUsername(),
                u.getEmail(),
                phone,
                fullName,
                u.getRole(),
                u.getAvatarUrl(),
                u.getIsActive(),
                u.getCreatedAt()
        );
    }

    public List<UserSummaryResponse> getAllUsers() {
        return userRepository.findAll().stream()
                .map(this::toUserSummary)
                .toList();
    }

    @Transactional
    public UserSummaryResponse toggleUserActive(Integer userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        user.setIsActive(!Boolean.TRUE.equals(user.getIsActive()));
        User saved = userRepository.save(user);
        return toUserSummary(saved);
    }

    @Transactional
    public UserSummaryResponse updateUserRole(Integer userId, String role) {
        String normalized = role.toUpperCase();
        if (!VALID_ROLES.contains(normalized)) {
            throw new BadRequestException("Invalid role: " + role);
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        user.setRole(normalized);
        User saved = userRepository.save(user);
        return toUserSummary(saved);
    }

    public List<StaffResponse> getAllStaff() {
        return staffRepository.findAll().stream()
                .map(s -> new StaffResponse(
                        s.getStaffId(),
                        s.getUser() != null ? s.getUser().getUserId() : null,
                        s.getUser() != null ? s.getUser().getUsername() : null,
                        s.getFullName(),
                        s.getPosition(),
                        s.getEmail(),
                        s.getPhone(),
                        s.getUser() != null ? s.getUser().getRole() : "RECEPTIONIST",
                        s.getUser() != null ? s.getUser().getIsActive() : true
                ))
                .toList();
    }

    @Transactional
    public StaffResponse createStaff(CreateStaffRequest req) {
        String normalizedRole = req.role().toUpperCase();
        if (!"ADMIN".equals(normalizedRole) && !"RECEPTIONIST".equals(normalizedRole)) {
            throw new BadRequestException("Staff role must be ADMIN or RECEPTIONIST");
        }
        if (userRepository.existsByUsername(req.username())) {
            throw new BadRequestException("Username already exists");
        }
        if (userRepository.existsByEmail(req.email())) {
            throw new BadRequestException("Email already exists");
        }

        User user = userRepository.save(User.builder()
                .username(req.username())
                .email(req.email())
                .passwordHash(passwordEncoder.encode(req.password()))
                .role(normalizedRole)
                .isActive(true)
                .build());

        Staff staff = staffRepository.save(Staff.builder()
                .user(user)
                .fullName(req.fullName())
                .position(req.position())
                .email(req.email())
                .phone(req.phone())
                .build());

        return new StaffResponse(
                staff.getStaffId(),
                user.getUserId(),
                user.getUsername(),
                staff.getFullName(),
                staff.getPosition(),
                staff.getEmail(),
                staff.getPhone(),
                user.getRole(),
                user.getIsActive()
        );
    }

    @Transactional
    public void deleteUser(Integer userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        if ("admin".equalsIgnoreCase(user.getUsername())) {
            throw new BadRequestException("Cannot delete primary admin account");
        }
        staffRepository.findAll().stream()
                .filter(s -> s.getUser() != null && userId.equals(s.getUser().getUserId()))
                .forEach(staffRepository::delete);
        userRepository.delete(user);
    }
}
