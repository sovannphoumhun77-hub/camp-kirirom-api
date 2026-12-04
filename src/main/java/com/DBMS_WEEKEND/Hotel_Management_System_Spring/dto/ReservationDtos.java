package com.DBMS_WEEKEND.Hotel_Management_System_Spring.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class ReservationDtos {

    public record CreateReservationRequest(
            Integer guestId,
            @NotNull Integer roomId,
            @NotNull @FutureOrPresent LocalDate checkInDate,
            @NotNull LocalDate checkOutDate
    ) {}

    public record WalkInBookingRequest(
            @NotBlank String fullName,
            @NotBlank String email,
            @NotBlank String phone,
            String idNumber,
            @NotNull Integer roomId,
            @NotNull @FutureOrPresent LocalDate checkInDate,
            @NotNull LocalDate checkOutDate,
            String paymentMethod,
            BigDecimal cashAmount,
            BigDecimal bankAmount,
            String bankChannel
    ) {}

    public record UpdateReservationStatusRequest(
            @NotBlank String status
    ) {}

    public record ReservationResponse(
            Integer reservationId,
            Integer guestId,
            String guestName,
            Integer roomId,
            String roomNumber,
            String roomTypeName,
            LocalDate checkInDate,
            LocalDate checkOutDate,
            String status,
            BigDecimal totalAmount,
            LocalDateTime createdAt
    ) {}
}
