package com.DBMS_WEEKEND.Hotel_Management_System_Spring.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "property_listings")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PropertyListing {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "listing_id")
    private Integer listingId;

    @Column(nullable = false, length = 140)
    private String name;

    @Column(name = "listing_type", nullable = false, length = 20)
    private String listingType; // RESORT or HOTEL

    @Column(name = "room_code", length = 30)
    private String roomCode;

    @Column(name = "availability_status", length = 20)
    private String availabilityStatus; // AVAILABLE or BOOKED

    @Column(nullable = false, length = 140)
    private String location;

    @Column(length = 1200)
    private String description;

    @Column(name = "price_per_night", nullable = false, precision = 10, scale = 2)
    private BigDecimal pricePerNight;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(name = "gallery_urls", columnDefinition = "NVARCHAR(MAX)")
    private String galleryUrls;

    @Column(length = 300)
    private String amenities;

    @Column(name = "created_by", length = 80)
    private String createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
