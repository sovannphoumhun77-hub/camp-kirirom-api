package com.DBMS_WEEKEND.Hotel_Management_System_Spring.repository;

import com.DBMS_WEEKEND.Hotel_Management_System_Spring.model.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface ReservationRepository extends JpaRepository<Reservation, Integer> {

    @Query("SELECT r FROM Reservation r JOIN FETCH r.guest JOIN FETCH r.room rm JOIN FETCH rm.roomType")
    List<Reservation> findAllWithDetails();

    @Query("SELECT r FROM Reservation r JOIN FETCH r.guest g JOIN FETCH r.room rm JOIN FETCH rm.roomType WHERE g.guestId = :guestId")
    List<Reservation> findByGuestIdWithDetails(@Param("guestId") Integer guestId);

    @Query("""
            SELECT COUNT(r) > 0 FROM Reservation r
            WHERE r.room.roomId = :roomId
              AND r.status IN ('PENDING', 'CONFIRMED', 'CHECKED_IN')
              AND r.checkInDate < :checkOutDate
              AND r.checkOutDate > :checkInDate
            """)
    boolean hasOverlappingReservation(
            @Param("roomId") Integer roomId,
            @Param("checkInDate") LocalDate checkInDate,
            @Param("checkOutDate") LocalDate checkOutDate
    );
}
