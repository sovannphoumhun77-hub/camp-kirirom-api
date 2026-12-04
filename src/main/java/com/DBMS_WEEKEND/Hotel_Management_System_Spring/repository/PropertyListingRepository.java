package com.DBMS_WEEKEND.Hotel_Management_System_Spring.repository;

import com.DBMS_WEEKEND.Hotel_Management_System_Spring.model.PropertyListing;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PropertyListingRepository extends JpaRepository<PropertyListing, Integer> {
    List<PropertyListing> findAllByOrderByListingIdDesc();
    List<PropertyListing> findByListingTypeOrderByListingIdDesc(String listingType);
    Optional<PropertyListing> findByRoomCode(String roomCode);
}
