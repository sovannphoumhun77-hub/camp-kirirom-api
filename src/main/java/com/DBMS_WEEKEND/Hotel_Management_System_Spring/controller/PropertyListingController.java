package com.DBMS_WEEKEND.Hotel_Management_System_Spring.controller;

import com.DBMS_WEEKEND.Hotel_Management_System_Spring.exception.ResourceNotFoundException;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.model.PropertyListing;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.repository.PropertyListingRepository;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.service.StorageService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/listings")
@RequiredArgsConstructor
public class PropertyListingController {

    private final PropertyListingRepository listingRepository;
    private final StorageService storageService;

    public record ListingRequest(
            @NotBlank String name,
            @NotBlank String listingType,
            String roomCode,
            String availabilityStatus,
            @NotBlank String location,
            String description,
            @NotNull @DecimalMin("0.00") BigDecimal pricePerNight,
            String amenities
    ) {}

    @GetMapping
    public ResponseEntity<List<PropertyListing>> getAllListings(
            @RequestParam(required = false) String type
    ) {
        if (type != null && !type.isBlank()) {
            return ResponseEntity.ok(listingRepository.findByListingTypeOrderByListingIdDesc(type.toUpperCase()));
        }
        return ResponseEntity.ok(listingRepository.findAllByOrderByListingIdDesc());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    public ResponseEntity<PropertyListing> createListing(
            @Valid @RequestBody ListingRequest req,
            Authentication auth
    ) {
        String normalizedType = "HOTEL".equalsIgnoreCase(req.listingType()) ? "HOTEL" : "RESORT";
        String status = req.availabilityStatus() != null && !req.availabilityStatus().isBlank()
                ? req.availabilityStatus().trim().toUpperCase()
                : "AVAILABLE";
        PropertyListing saved = listingRepository.save(PropertyListing.builder()
                .name(req.name().trim())
                .listingType(normalizedType)
                .roomCode(req.roomCode() != null ? req.roomCode().trim() : null)
                .availabilityStatus(status)
                .location(req.location().trim())
                .description(req.description() != null ? req.description().trim() : "")
                .pricePerNight(req.pricePerNight())
                .amenities(req.amenities() != null ? req.amenities().trim() : "")
                .createdBy(auth != null ? auth.getName() : "staff")
                .build());
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PutMapping("/{listingId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    public ResponseEntity<PropertyListing> updateListing(
            @PathVariable Integer listingId,
            @Valid @RequestBody ListingRequest req
    ) {
        PropertyListing listing = listingRepository.findById(listingId)
                .orElseThrow(() -> new ResourceNotFoundException("Listing not found: " + listingId));
        listing.setName(req.name().trim());
        listing.setListingType("HOTEL".equalsIgnoreCase(req.listingType()) ? "HOTEL" : "RESORT");
        if (req.roomCode() != null) listing.setRoomCode(req.roomCode().trim());
        if (req.availabilityStatus() != null && !req.availabilityStatus().isBlank()) {
            listing.setAvailabilityStatus(req.availabilityStatus().trim().toUpperCase());
        }
        listing.setLocation(req.location().trim());
        listing.setDescription(req.description() != null ? req.description().trim() : "");
        listing.setPricePerNight(req.pricePerNight());
        listing.setAmenities(req.amenities() != null ? req.amenities().trim() : "");
        return ResponseEntity.ok(listingRepository.save(listing));
    }

    @PostMapping("/{listingId}/photo")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    public ResponseEntity<PropertyListing> uploadListingPhoto(
            @PathVariable Integer listingId,
            @RequestParam("file") MultipartFile file
    ) {
        PropertyListing listing = listingRepository.findById(listingId)
                .orElseThrow(() -> new ResourceNotFoundException("Listing not found: " + listingId));
        String imageUrl = storageService.uploadImage(file, "listings");
        if (listing.getImageUrl() == null || listing.getImageUrl().isBlank()) {
            listing.setImageUrl(imageUrl);
        }
        List<String> gallery = new ArrayList<>();
        if (listing.getGalleryUrls() != null && !listing.getGalleryUrls().isBlank()) {
            Arrays.stream(listing.getGalleryUrls().split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .forEach(gallery::add);
        }
        gallery.add(imageUrl);
        listing.setGalleryUrls(String.join(",", gallery));
        return ResponseEntity.ok(listingRepository.save(listing));
    }

    @PostMapping("/{listingId}/photos")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    public ResponseEntity<PropertyListing> uploadListingPhotos(
            @PathVariable Integer listingId,
            @RequestParam("files") MultipartFile[] files
    ) {
        PropertyListing listing = listingRepository.findById(listingId)
                .orElseThrow(() -> new ResourceNotFoundException("Listing not found: " + listingId));
        List<String> gallery = new ArrayList<>();
        if (listing.getGalleryUrls() != null && !listing.getGalleryUrls().isBlank()) {
            Arrays.stream(listing.getGalleryUrls().split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .forEach(gallery::add);
        }
        for (MultipartFile file : files) {
            if (file != null && !file.isEmpty()) {
                String url = storageService.uploadImage(file, "listings");
                if (listing.getImageUrl() == null || listing.getImageUrl().isBlank()) {
                    listing.setImageUrl(url);
                }
                gallery.add(url);
            }
        }
        listing.setGalleryUrls(String.join(",", gallery));
        return ResponseEntity.ok(listingRepository.save(listing));
    }

    @DeleteMapping("/{listingId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    public ResponseEntity<Void> deleteListing(@PathVariable Integer listingId) {
        listingRepository.deleteById(listingId);
        return ResponseEntity.noContent().build();
    }
}
