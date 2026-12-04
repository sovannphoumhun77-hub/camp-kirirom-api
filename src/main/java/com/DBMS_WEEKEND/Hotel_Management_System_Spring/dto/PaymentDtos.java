package com.DBMS_WEEKEND.Hotel_Management_System_Spring.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class PaymentDtos {

    public record CreatePaymentRequest(
            @NotNull Integer reservationId,
            @NotNull @DecimalMin("0.01") BigDecimal amount,
            @NotBlank String paymentMethod,
            String providerNote
    ) {}

    public record PaymentResponse(
            Integer paymentId,
            Integer reservationId,
            String guestName,
            String roomNumber,
            BigDecimal amount,
            String paymentMethod,
            LocalDateTime paymentDate,
            String status
    ) {}
}
