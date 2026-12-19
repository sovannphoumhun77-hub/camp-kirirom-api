package com.DBMS_WEEKEND.Hotel_Management_System_Spring.service;

import com.DBMS_WEEKEND.Hotel_Management_System_Spring.dto.AuthDtos.SendPinResponse;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.exception.BadRequestException;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.repository.GuestRepository;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.repository.UserRepository;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailVerificationService {

    private static final long PIN_TTL_SECONDS = 600; // 10 minutes
    private static final long RESEND_COOLDOWN_SECONDS = 60;
    private static final int MAX_VERIFY_ATTEMPTS = 5;
    private static final int MAX_HOURLY_SENDS = 50;
    private static final String SENDER_DISPLAY_NAME = "CAMP Kirirom Resort";

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(8))
            .build();

    private final UserRepository userRepository;
    private final GuestRepository guestRepository;
    private final JsonMapper jsonMapper;

    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String smtpUsername;

    @Value("${app.mail.webhook-url:}")
    private String mailWebhookUrl;

    @Value("${app.mail.webhook-secret:}")
    private String mailWebhookSecret;

    @Value("${app.mail.dev-pin-fallback:false}")
    private boolean devPinFallback;

    private record PinEntry(String pin, Instant createdAt, Instant expiresAt, AtomicInteger failedAttempts) {}

    private final Map<String, PinEntry> pinStore = new ConcurrentHashMap<>();
    private final Deque<Instant> recentSendTimestamps = new ConcurrentLinkedDeque<>();

    public SendPinResponse sendVerificationPin(String rawEmail) {
        String email = rawEmail.trim().toLowerCase();
        Instant now = Instant.now();

        // Clean up expired PIN entries to prevent unbounded memory growth
        pinStore.values().removeIf(entry -> now.isAfter(entry.expiresAt()));

        if (userRepository.existsByEmail(email) || guestRepository.existsByEmail(email)) {
            throw new BadRequestException("Email is already registered");
        }

        // Per-email resend cooldown (60 seconds)
        PinEntry existing = pinStore.get(email);
        if (existing != null) {
            long elapsed = Duration.between(existing.createdAt(), now).getSeconds();
            if (elapsed < RESEND_COOLDOWN_SECONDS) {
                long waitSeconds = RESEND_COOLDOWN_SECONDS - elapsed;
                throw new ResponseStatusException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "Please wait " + waitSeconds + " seconds before requesting a new PIN."
                );
            }
        }

        // Global hourly rate cap to protect Gmail / Apps Script quota
        enforceHourlySendLimit(now);

        String pin = String.format("%06d", RANDOM.nextInt(1_000_000));
        PinEntry newEntry = new PinEntry(pin, now, now.plusSeconds(PIN_TTL_SECONDS), new AtomicInteger(0));
        pinStore.put(email, newEntry);

        String subject = "CAMP Kirirom Resort — Your 6-Digit Verification PIN";
        String textBody = buildPlainTextEmail(pin);
        String htmlBody = buildHtmlEmail(pin);

        // 1. Primary: HTTPS Webhook (Google Apps Script) — works over port 443 on Render Free
        if (mailWebhookUrl != null && !mailWebhookUrl.isBlank()) {
            if (sendViaWebhook(email, subject, textBody, htmlBody)) {
                recentSendTimestamps.addLast(now);
                log.info("Sent 6-digit verification PIN via HTTPS webhook to {}", email);
                return new SendPinResponse("6-digit verification PIN sent to " + email, true, null);
            }
        }

        // 2. Local / Direct SMTP (leave SPRING_MAIL_USERNAME unset on Render to skip 5s timeout)
        boolean smtpReady = mailSender != null && smtpUsername != null && !smtpUsername.isBlank();
        if (smtpReady) {
            if (sendViaSmtp(email, subject, textBody, htmlBody)) {
                recentSendTimestamps.addLast(now);
                log.info("Sent 6-digit verification PIN via SMTP to {}", email);
                return new SendPinResponse("6-digit verification PIN sent to " + email, true, null);
            }
        }

        // 3. Dev-only fallback (disabled in production by default)
        if (devPinFallback) {
            log.info("[DEV PIN FALLBACK] 6-digit verification PIN for {} is: {}", email, pin);
            return new SendPinResponse(
                    "Development mode: enter the 6-digit PIN shown below to finish signing up.",
                    false,
                    pin
            );
        }

        // Production safety: do not keep an unsent PIN or leak it in the response
        pinStore.remove(email, newEntry);
        throw new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Email verification service is temporarily unavailable. Please try again in a moment."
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
            pinStore.remove(email, entry);
            throw new BadRequestException("Verification PIN has expired. Please request a new PIN.");
        }

        boolean matches = MessageDigest.isEqual(
                entry.pin().getBytes(StandardCharsets.UTF_8),
                pin.trim().getBytes(StandardCharsets.UTF_8)
        );
        if (!matches) {
            int attempts = entry.failedAttempts().incrementAndGet();
            if (attempts >= MAX_VERIFY_ATTEMPTS) {
                pinStore.remove(email, entry);
                throw new BadRequestException("Too many incorrect PIN attempts. Please request a new PIN.");
            }
            throw new BadRequestException("Incorrect 6-digit verification PIN");
        }

        // Atomic consumption: prevent concurrent double-use of the same PIN
        if (!pinStore.remove(email, entry)) {
            throw new BadRequestException("Verification PIN has already been used. Please request a new PIN.");
        }
    }

    private boolean sendViaWebhook(String to, String subject, String textBody, String htmlBody) {
        try {
            Map<String, String> payload = new LinkedHashMap<>();
            payload.put("secret", mailWebhookSecret != null ? mailWebhookSecret : "");
            payload.put("to", to);
            payload.put("subject", subject);
            payload.put("text", textBody);
            payload.put("html", htmlBody);

            String json = jsonMapper.writeValueAsString(payload);
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(mailWebhookUrl.trim()))
                    .timeout(Duration.ofSeconds(12))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> resp = HTTP_CLIENT.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() != 200) {
                log.warn("Mail webhook returned HTTP {} for {}", resp.statusCode(), to);
                return false;
            }

            // Apps Script returns HTTP 200 with HTML on script/auth errors; require JSON {"ok":true}
            JsonNode body = jsonMapper.readTree(resp.body());
            if (body != null && body.path("ok").asBoolean(false)) {
                return true;
            }
            log.warn("Mail webhook rejected send for {}: {}", to, body != null ? body.path("error").asString("unknown") : "non-JSON response");
            return false;
        } catch (Exception ex) {
            log.warn("Mail webhook failed for {} ({})", to, ex.getMessage());
            return false;
        }
    }

    private boolean sendViaSmtp(String to, String subject, String textBody, String htmlBody) {
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, StandardCharsets.UTF_8.name());
            helper.setFrom(smtpUsername, SENDER_DISPLAY_NAME);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(textBody, htmlBody);
            mailSender.send(mimeMessage);
            return true;
        } catch (Exception ex) {
            log.warn("SMTP send failed for {} ({})", to, ex.getMessage());
            return false;
        }
    }

    private void enforceHourlySendLimit(Instant now) {
        Instant oneHourAgo = now.minus(Duration.ofHours(1));
        while (true) {
            Instant oldest = recentSendTimestamps.peekFirst();
            if (oldest == null || !oldest.isBefore(oneHourAgo)) {
                break;
            }
            recentSendTimestamps.pollFirst();
        }
        if (recentSendTimestamps.size() >= MAX_HOURLY_SENDS) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Too many verification emails sent recently. Please try again later."
            );
        }
    }

    private static String buildPlainTextEmail(String pin) {
        return "Welcome to CAMP Kirirom Mountain Resort!\n\n"
                + "Your 6-digit email verification PIN is: " + pin + "\n\n"
                + "This code expires in 10 minutes. If you did not request this, please ignore this email.\n\n"
                + "— CAMP Kirirom Resort";
    }

    private static String buildHtmlEmail(String pin) {
        return """
                <!DOCTYPE html>
                <html lang="en">
                <head><meta charset="UTF-8"></head>
                <body style="margin:0;padding:0;background-color:#f4f5f0;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;">
                  <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="padding:32px 16px;">
                    <tr>
                      <td align="center">
                        <table role="presentation" width="100%%" style="max-width:480px;background:#ffffff;border-radius:16px;overflow:hidden;box-shadow:0 4px 20px rgba(18,60,44,0.08);">
                          <tr>
                            <td style="background:#123c2c;padding:28px 32px;text-align:center;">
                              <div style="font-size:12px;letter-spacing:2.5px;text-transform:uppercase;color:#a7d7c5;font-weight:600;">Kirirom National Park · Cambodia</div>
                              <div style="font-size:24px;font-weight:700;color:#ffffff;margin-top:6px;letter-spacing:1px;">CAMP KIRIROM</div>
                            </td>
                          </tr>
                          <tr>
                            <td style="padding:32px;">
                              <h2 style="margin:0 0 12px;font-size:20px;color:#1a2e25;">Verify your email address</h2>
                              <p style="margin:0 0 24px;font-size:14px;line-height:1.6;color:#4b5563;">
                                Welcome to <strong>CAMP Kirirom Mountain Resort</strong>. Enter the 6-digit verification PIN below to complete your guest account registration.
                              </p>
                              <div style="background:#f3f7f5;border:1px solid #d1e3db;border-radius:12px;padding:20px;text-align:center;margin-bottom:24px;">
                                <div style="font-size:11px;text-transform:uppercase;letter-spacing:1.8px;color:#4b6b5c;margin-bottom:8px;">Your Verification PIN</div>
                                <div style="font-size:34px;font-weight:700;letter-spacing:10px;color:#123c2c;font-family:'Courier New',monospace;">%s</div>
                              </div>
                              <p style="margin:0;font-size:13px;line-height:1.5;color:#6b7280;">
                                This code expires in <strong>10 minutes</strong>. If you did not create an account with CAMP Kirirom, you can safely ignore this email.
                              </p>
                            </td>
                          </tr>
                          <tr>
                            <td style="background:#f9faf8;padding:16px 32px;text-align:center;border-top:1px solid #eef0ec;">
                              <span style="font-size:12px;color:#9ca3af;">© 2026 CAMP Kirirom Resort · Automated Security Message</span>
                            </td>
                          </tr>
                        </table>
                      </td>
                    </tr>
                  </table>
                </body>
                </html>
                """.formatted(pin);
    }
}
