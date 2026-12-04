package com.DBMS_WEEKEND.Hotel_Management_System_Spring.service;

import com.DBMS_WEEKEND.Hotel_Management_System_Spring.dto.AuthDtos.SendPinResponse;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.exception.BadRequestException;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.repository.GuestRepository;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailVerificationService {

    private static final long PIN_TTL_SECONDS = 600; // 10 minutes
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final GuestRepository guestRepository;

    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String smtpUsername;

    private record PinEntry(String pin, Instant expiresAt) {}

    private final Map<String, PinEntry> pinStore = new ConcurrentHashMap<>();

    public SendPinResponse sendVerificationPin(String rawEmail) {
        String email = rawEmail.trim().toLowerCase();
        if (userRepository.existsByEmail(email) || guestRepository.existsByEmail(email)) {
            throw new BadRequestException("Email is already registered");
        }

        String pin = String.format("%06d", RANDOM.nextInt(1_000_000));
        pinStore.put(email, new PinEntry(pin, Instant.now().plusSeconds(PIN_TTL_SECONDS)));

        boolean smtpReady = mailSender != null && smtpUsername != null && !smtpUsername.isBlank();
        if (smtpReady) {
            try {
                SimpleMailMessage mail = new SimpleMailMessage();
                mail.setFrom(smtpUsername);
                mail.setTo(email);
                mail.setSubject("CAMP Kirirom Resort — Your 6-Digit Verification PIN");
                mail.setText(
                        "Welcome to CAMP Kirirom Mountain Resort!\n\n" +
                        "Your 6-digit email verification PIN is: " + pin + "\n\n" +
                        "This code expires in 10 minutes. If you did not request this, please ignore this email."
                );
                mailSender.send(mail);
                log.info("Sent 6-digit verification PIN via SMTP to {}", email);
                return new SendPinResponse("6-digit verification PIN sent to " + email, true, null);
            } catch (Exception ex) {
                log.warn("SMTP send failed for {} ({}). Falling back to dev PIN log.", email, ex.getMessage());
            }
        }

        log.info("[DEV SMTP FALLBACK] 6-digit verification PIN for {} is: {}", email, pin);
        return new SendPinResponse(
                "SMTP not configured yet — use the dev PIN shown below (or configure SMTP_USERNAME & SMTP_PASSWORD).",
                false,
                pin
        );
    }

    public void verifyPin(String rawEmail, String pin) {
        if (pin == null || !pin.trim().matches("\\d{6}")) {
            throw new BadRequestException("Please enter a valid 6-digit email verification PIN");
        }
        String email = rawEmail.trim().toLowerCase();
        PinEntry entry = pinStore.get(email);
        if (entry == null) {
            throw new BadRequestException("No verification PIN found for this email. Please request a new PIN.");
        }
        if (Instant.now().isAfter(entry.expiresAt())) {
            pinStore.remove(email);
            throw new BadRequestException("Verification PIN has expired. Please request a new PIN.");
        }
        if (!entry.pin().equals(pin.trim())) {
            throw new BadRequestException("Incorrect 6-digit verification PIN");
        }
        pinStore.remove(email);
    }
}
