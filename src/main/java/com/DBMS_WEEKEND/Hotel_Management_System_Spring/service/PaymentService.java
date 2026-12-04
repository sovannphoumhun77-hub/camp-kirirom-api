package com.DBMS_WEEKEND.Hotel_Management_System_Spring.service;

import com.DBMS_WEEKEND.Hotel_Management_System_Spring.dto.PaymentDtos.CreatePaymentRequest;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.dto.PaymentDtos.PaymentResponse;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.exception.BadRequestException;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.exception.ResourceNotFoundException;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.model.Payment;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.model.Reservation;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.repository.PaymentRepository;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.repository.ReservationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private static final Set<String> VALID_METHODS =
            Set.of("CASH", "CREDIT_CARD", "DEBIT_CARD", "BANK_TRANSFER", "ONLINE");

    private final PaymentRepository paymentRepository;
    private final ReservationRepository reservationRepository;

    public List<PaymentResponse> getAllPayments() {
        return paymentRepository.findAllWithDetails().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public PaymentResponse createPayment(CreatePaymentRequest req) {
        String method = req.paymentMethod().toUpperCase();
        if (!VALID_METHODS.contains(method)) {
            throw new BadRequestException("Invalid payment method: " + req.paymentMethod());
        }

        Reservation reservation = reservationRepository.findById(req.reservationId())
                .orElseThrow(() -> new ResourceNotFoundException("Reservation not found: " + req.reservationId()));

        Payment saved = paymentRepository.save(Payment.builder()
                .reservation(reservation)
                .amount(req.amount())
                .paymentMethod(method)
                .status("COMPLETED")
                .build());

        if ("PENDING".equals(reservation.getStatus())) {
            reservation.setStatus("CONFIRMED");
            reservationRepository.save(reservation);
        }

        return toResponse(saved);
    }

    private PaymentResponse toResponse(Payment p) {
        return new PaymentResponse(
                p.getPaymentId(),
                p.getReservation().getReservationId(),
                p.getReservation().getGuest().getFullName(),
                p.getReservation().getRoom().getRoomNumber(),
                p.getAmount(),
                p.getPaymentMethod(),
                p.getPaymentDate(),
                p.getStatus()
        );
    }
}
