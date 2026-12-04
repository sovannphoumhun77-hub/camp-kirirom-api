package com.DBMS_WEEKEND.Hotel_Management_System_Spring.repository;

import com.DBMS_WEEKEND.Hotel_Management_System_Spring.model.Guest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface GuestRepository extends JpaRepository<Guest, Integer> {
    Optional<Guest> findByUser_UserId(Integer userId);
    Optional<Guest> findByEmail(String email);
    boolean existsByEmail(String email);
    boolean existsByIdNumber(String idNumber);
}
