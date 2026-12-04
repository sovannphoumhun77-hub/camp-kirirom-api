package com.DBMS_WEEKEND.Hotel_Management_System_Spring.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class RoomDtos {

    public record RoomTypeRequest(
            @NotBlank String typeName,
            String description,
            @NotNull @DecimalMin("0.01") BigDecimal baseRate,
            @NotNull @Min(1) Integer maxOccupancy,
            String imageUrl
    ) {}

    public record RoomTypeResponse(
            Integer roomTypeId,
            String typeName,
            String description,
            BigDecimal baseRate,
            Integer maxOccupancy,
            String imageUrl
    ) {}

    public record RoomRequest(
            @NotNull Integer roomTypeId,
            @NotBlank String roomNumber,
            @NotNull @Min(0) Integer floorNumber,
            String imageUrl
    ) {}

    public record RoomResponse(
            Integer roomId,
            Integer roomTypeId,
            String typeName,
            BigDecimal baseRate,
            Integer maxOccupancy,
            String roomNumber,
            Integer floorNumber,
            String status,
            String imageUrl
    ) {}

    public record RoomStatusUpdateRequest(
            @NotBlank String status
    ) {}
}
