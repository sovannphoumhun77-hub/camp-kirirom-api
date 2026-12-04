package com.DBMS_WEEKEND.Hotel_Management_System_Spring.repository;

import com.DBMS_WEEKEND.Hotel_Management_System_Spring.model.ServiceItem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceItemRepository extends JpaRepository<ServiceItem, Integer> {
}
