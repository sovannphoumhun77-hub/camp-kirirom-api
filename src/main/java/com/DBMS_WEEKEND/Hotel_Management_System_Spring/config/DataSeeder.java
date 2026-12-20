package com.DBMS_WEEKEND.Hotel_Management_System_Spring.config;

import com.DBMS_WEEKEND.Hotel_Management_System_Spring.model.*;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final StaffRepository staffRepository;
    private final GuestRepository guestRepository;
    private final RoomRepository roomRepository;
    private final ReservationRepository reservationRepository;
    private final PaymentRepository paymentRepository;
    private final AuditLogRepository auditLogRepository;
    private final ResortExpenseRepository resortExpenseRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        if (!userRepository.existsByUsername("admin")) {
            User admin = userRepository.save(User.builder()
                    .username("admin")
                    .email("admin@camp.com")
                    .passwordHash(passwordEncoder.encode("Admin123!"))
                    .role("ADMIN")
                    .isActive(true)
                    .build());

            staffRepository.save(Staff.builder()
                    .user(admin)
                    .fullName("CAMP Admin")
                    .position("Hotel Manager")
                    .email("admin@camp.com")
                    .phone("012000001")
                    .build());
        }

        if (!userRepository.existsByUsername("staff")) {
            User staffUser = userRepository.save(User.builder()
                    .username("staff")
                    .email("staff@camp.com")
                    .passwordHash(passwordEncoder.encode("Staff123!"))
                    .role("RECEPTIONIST")
                    .isActive(true)
                    .build());

            staffRepository.save(Staff.builder()
                    .user(staffUser)
                    .fullName("Sokha Reception")
                    .position("Cashier Desk 1 · Front Desk")
                    .email("staff@camp.com")
                    .phone("012000002")
                    .build());
        }

        // Seed 4 Cashier Center Staff accounts (ACL: RECEPTIONIST — sell/book rooms for guests)
        seedCashierStaff("staff1", "staff1@camp.com", "Sokha Meas", "Cashier Desk 1 · Front Desk", "012100001");
        seedCashierStaff("staff2", "staff2@camp.com", "Vanna Dara", "Cashier Desk 2 · Walk-In & Camping", "012100002");
        seedCashierStaff("staff3", "staff3@camp.com", "Borey Sok", "Cashier Desk 3 · Evening & Night Shift", "012100003");
        seedCashierStaff("staff4", "staff4@camp.com", "Chantrea Keo", "Cashier Desk 4 · VIP & Tour Packages", "012100004");

        // Seed a ready-to-use demo Guest account for presentations
        if (!userRepository.existsByUsername("guest")) {
            User guestUser = userRepository.save(User.builder()
                    .username("guest")
                    .email("guest@camp.com")
                    .passwordHash(passwordEncoder.encode("Guest123!"))
                    .role("GUEST")
                    .isActive(true)
                    .build());

            guestRepository.save(Guest.builder()
                    .user(guestUser)
                    .fullName("CAMP Demo Guest")
                    .email("guest@camp.com")
                    .phone("012999888")
                    .idNumber("CAMP-GUEST-001")
                    .build());
        }
    }

    private Guest createDemoGuest(String username, String email, String fullName, String phone, String idNumber) {
        return guestRepository.findAll().stream()
                .filter(g -> email.equals(g.getEmail()))
                .findFirst()
                .orElseGet(() -> {
                    User u = userRepository.findByUsername(username).orElseGet(() ->
                            userRepository.save(User.builder()
                                    .username(username)
                                    .email(email)
                                    .passwordHash(passwordEncoder.encode("Password123!"))
                                    .role("GUEST")
                                    .isActive(true)
                                    .build())
                    );
                    return guestRepository.save(Guest.builder()
                            .user(u)
                            .fullName(fullName)
                            .email(email)
                            .phone(phone)
                            .idNumber(idNumber)
                            .build());
                });
    }

    private void createDemoBookingWithPayment(
            Guest guest,
            Room room,
            LocalDate checkIn,
            LocalDate checkOut,
            BigDecimal total,
            String status,
            String paymentMethod
    ) {
        Reservation res = reservationRepository.save(Reservation.builder()
                .guest(guest)
                .room(room)
                .checkInDate(checkIn)
                .checkOutDate(checkOut)
                .status(status)
                .totalAmount(total)
                .build());

        paymentRepository.save(Payment.builder()
                .reservation(res)
                .amount(total)
                .paymentMethod(paymentMethod)
                .status("COMPLETED")
                .build());
    }

    private void seedCashierStaff(String username, String email, String fullName, String position, String phone) {
        if (userRepository.existsByUsername(username)) {
            return;
        }
        User staffUser = userRepository.save(User.builder()
                .username(username)
                .email(email)
                .passwordHash(passwordEncoder.encode("Staff123!"))
                .role("RECEPTIONIST")
                .isActive(true)
                .build());

        staffRepository.save(Staff.builder()
                .user(staffUser)
                .fullName(fullName)
                .position(position)
                .email(email)
                .phone(phone)
                .build());
    }
}
