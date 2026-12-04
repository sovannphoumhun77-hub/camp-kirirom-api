package com.DBMS_WEEKEND.Hotel_Management_System_Spring.repository;

import com.DBMS_WEEKEND.Hotel_Management_System_Spring.model.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Integer> {
    List<Payment> findByReservation_ReservationId(Integer reservationId);

    @Query("SELECT p FROM Payment p JOIN FETCH p.reservation r JOIN FETCH r.guest JOIN FETCH r.room ORDER BY p.paymentDate DESC")
    List<Payment> findAllWithDetails();
}
