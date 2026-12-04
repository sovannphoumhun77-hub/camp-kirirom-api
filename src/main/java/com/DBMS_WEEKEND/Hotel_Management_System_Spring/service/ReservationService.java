package com.DBMS_WEEKEND.Hotel_Management_System_Spring.service;

import com.DBMS_WEEKEND.Hotel_Management_System_Spring.dto.ReservationDtos.*;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.model.Guest;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.model.Payment;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.model.PropertyListing;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.model.Reservation;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.model.Room;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.model.User;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.exception.BadRequestException;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.exception.ResourceNotFoundException;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.repository.GuestRepository;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.repository.PaymentRepository;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.repository.PropertyListingRepository;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.repository.ReservationRepository;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.repository.RoomRepository;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ReservationService {

    private static final Set<String> VALID_RESERVATION_STATUSES =
            Set.of("PENDING", "CONFIRMED", "CHECKED_IN", "CHECKED_OUT", "CANCELLED");

    private final ReservationRepository reservationRepository;
    private final GuestRepository guestRepository;
    private final RoomRepository roomRepository;
    private final UserRepository userRepository;
    private final PaymentRepository paymentRepository;
    private final PropertyListingRepository propertyListingRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public List<ReservationResponse> getReservations(Authentication auth) {
        User user = userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        List<Reservation> list;
        if ("GUEST".equals(user.getRole())) {
            Guest guest = getOrCreateGuest(user);
            list = reservationRepository.findByGuestIdWithDetails(guest.getGuestId());
        } else {
            list = reservationRepository.findAllWithDetails();
        }
        return list.stream().map(this::toResponse).toList();
    }

    @Transactional
    public ReservationResponse createReservation(CreateReservationRequest req, Authentication auth) {
        if (!req.checkOutDate().isAfter(req.checkInDate())) {
            throw new BadRequestException("Check-out date must be after check-in date");
        }

        Room room = roomRepository.findById(req.roomId())
                .orElseThrow(() -> new ResourceNotFoundException("Room not found: " + req.roomId()));

        if ("MAINTENANCE".equals(room.getStatus())) {
            throw new BadRequestException("Room is currently under maintenance");
        }

        if (reservationRepository.hasOverlappingReservation(req.roomId(), req.checkInDate(), req.checkOutDate())) {
            throw new BadRequestException("Room is already booked for the selected dates");
        }

        Guest guest = resolveGuest(req.guestId(), auth);

        long nights = ChronoUnit.DAYS.between(req.checkInDate(), req.checkOutDate());
        BigDecimal nightlyRate = propertyListingRepository.findByRoomCode(room.getRoomNumber())
                .map(PropertyListing::getPricePerNight)
                .orElse(room.getRoomType().getBaseRate());
        BigDecimal totalAmount = nightlyRate.multiply(BigDecimal.valueOf(nights));

        Reservation saved = reservationRepository.save(Reservation.builder()
                .guest(guest)
                .room(room)
                .checkInDate(req.checkInDate())
                .checkOutDate(req.checkOutDate())
                .status("CONFIRMED")
                .totalAmount(totalAmount)
                .build());

        ReservationResponse response = toResponse(saved);
        messagingTemplate.convertAndSend("/topic/reservations", response);
        return response;
    }

    @Transactional
    public ReservationResponse createWalkInReservation(WalkInBookingRequest req, Authentication auth) {
        if (!req.checkOutDate().isAfter(req.checkInDate())) {
            throw new BadRequestException("Check-out date must be after check-in date");
        }

        Room room = roomRepository.findById(req.roomId())
                .orElseThrow(() -> new ResourceNotFoundException("Room not found: " + req.roomId()));

        if ("MAINTENANCE".equals(room.getStatus())) {
            throw new BadRequestException("Room is currently under maintenance");
        }

        if (reservationRepository.hasOverlappingReservation(req.roomId(), req.checkInDate(), req.checkOutDate())) {
            throw new BadRequestException("Room is already booked for the selected dates");
        }

        Guest guest = guestRepository.findByEmail(req.email().trim().toLowerCase())
                .orElseGet(() -> guestRepository.save(Guest.builder()
                        .fullName(req.fullName().trim())
                        .email(req.email().trim().toLowerCase())
                        .phone(req.phone().trim())
                        .idNumber(req.idNumber() != null && !req.idNumber().isBlank()
                                ? req.idNumber().trim()
                                : "WALKIN-" + System.currentTimeMillis())
                        .build()));

        long nights = ChronoUnit.DAYS.between(req.checkInDate(), req.checkOutDate());
        BigDecimal nightlyRate = propertyListingRepository.findByRoomCode(room.getRoomNumber())
                .map(PropertyListing::getPricePerNight)
                .orElse(room.getRoomType().getBaseRate());
        BigDecimal totalAmount = nightlyRate.multiply(BigDecimal.valueOf(nights));

        Reservation saved = reservationRepository.save(Reservation.builder()
                .guest(guest)
                .room(room)
                .checkInDate(req.checkInDate())
                .checkOutDate(req.checkOutDate())
                .status("CONFIRMED")
                .totalAmount(totalAmount)
                .build());

        String method = req.paymentMethod() != null && !req.paymentMethod().isBlank()
                ? req.paymentMethod().toUpperCase()
                : "CASH";

        if ("MIX".equals(method)) {
            BigDecimal cashPart = req.cashAmount() != null ? req.cashAmount() : BigDecimal.ZERO;
            BigDecimal bankPart = req.bankAmount() != null ? req.bankAmount() : totalAmount.subtract(cashPart);
            String bankMethod = req.bankChannel() != null && !req.bankChannel().isBlank()
                    ? req.bankChannel().toUpperCase()
                    : "ONLINE";

            if (cashPart.compareTo(BigDecimal.ZERO) > 0) {
                paymentRepository.save(Payment.builder()
                        .reservation(saved)
                        .amount(cashPart)
                        .paymentMethod("CASH")
                        .status("COMPLETED")
                        .build());
            }
            if (bankPart.compareTo(BigDecimal.ZERO) > 0) {
                paymentRepository.save(Payment.builder()
                        .reservation(saved)
                        .amount(bankPart)
                        .paymentMethod(bankMethod)
                        .status("COMPLETED")
                        .build());
            }
        } else {
            paymentRepository.save(Payment.builder()
                    .reservation(saved)
                    .amount(totalAmount)
                    .paymentMethod(method)
                    .status("COMPLETED")
                    .build());
        }

        ReservationResponse response = toResponse(saved);
        messagingTemplate.convertAndSend("/topic/reservations", response);
        return response;
    }

    @Transactional
    public ReservationResponse updateStatus(Integer reservationId, String status) {
        String normalized = status.toUpperCase();
        if (!VALID_RESERVATION_STATUSES.contains(normalized)) {
            throw new BadRequestException("Invalid reservation status: " + status);
        }

        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation not found: " + reservationId));

        reservation.setStatus(normalized);
        Reservation saved = reservationRepository.save(reservation);

        ReservationResponse response = toResponse(saved);
        messagingTemplate.convertAndSend("/topic/reservations", response);
        return response;
    }

    private Guest resolveGuest(Integer requestedGuestId, Authentication auth) {
        if (requestedGuestId != null) {
            return guestRepository.findById(requestedGuestId)
                    .orElseThrow(() -> new ResourceNotFoundException("Guest not found: " + requestedGuestId));
        }
        User user = userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return getOrCreateGuest(user);
    }

    private Guest getOrCreateGuest(User user) {
        return guestRepository.findByUser_UserId(user.getUserId())
                .orElseGet(() -> guestRepository.save(Guest.builder()
                        .user(user)
                        .fullName(user.getUsername())
                        .email(user.getEmail())
                        .phone("000000000")
                        .idNumber("USER-" + user.getUserId())
                        .build()));
    }

    private ReservationResponse toResponse(Reservation r) {
        return new ReservationResponse(
                r.getReservationId(),
                r.getGuest().getGuestId(),
                r.getGuest().getFullName(),
                r.getRoom().getRoomId(),
                r.getRoom().getRoomNumber(),
                r.getRoom().getRoomType().getTypeName(),
                r.getCheckInDate(),
                r.getCheckOutDate(),
                r.getStatus(),
                r.getTotalAmount(),
                r.getCreatedAt()
        );
    }
}
