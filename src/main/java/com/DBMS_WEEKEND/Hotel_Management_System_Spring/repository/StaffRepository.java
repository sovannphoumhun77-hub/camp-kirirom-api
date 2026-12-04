package com.DBMS_WEEKEND.Hotel_Management_System_Spring.repository;

import com.DBMS_WEEKEND.Hotel_Management_System_Spring.model.Staff;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StaffRepository extends JpaRepository<Staff, Integer> {
    Optional<Staff> findByUser_UserId(Integer userId);
}
