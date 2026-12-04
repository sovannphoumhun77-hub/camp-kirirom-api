package com.DBMS_WEEKEND.Hotel_Management_System_Spring.controller;

import com.DBMS_WEEKEND.Hotel_Management_System_Spring.model.ResortExpense;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.repository.ResortExpenseRepository;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/admin/finance")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class FinanceController {

    private final ResortExpenseRepository expenseRepository;

    public record CreateExpenseRequest(
            @NotBlank String title,
            @NotBlank String category,
            @NotNull @DecimalMin("0.01") BigDecimal amount,
            @NotBlank String paymentMethod,
            LocalDate expenseDate,
            String notes
    ) {}

    @GetMapping("/expenses")
    public ResponseEntity<List<ResortExpense>> getExpenses() {
        return ResponseEntity.ok(expenseRepository.findAllByOrderByExpenseDateDescExpenseIdDesc());
    }

    @PostMapping("/expenses")
    public ResponseEntity<ResortExpense> createExpense(
            @Valid @RequestBody CreateExpenseRequest req,
            Authentication auth
    ) {
        ResortExpense expense = expenseRepository.save(ResortExpense.builder()
                .title(req.title().trim())
                .category(req.category().trim())
                .amount(req.amount())
                .paymentMethod(req.paymentMethod().trim().toUpperCase())
                .expenseDate(req.expenseDate() != null ? req.expenseDate() : LocalDate.now())
                .notes(req.notes() != null ? req.notes().trim() : "")
                .recordedBy(auth != null ? auth.getName() : "admin")
                .build());
        return ResponseEntity.status(HttpStatus.CREATED).body(expense);
    }

    @DeleteMapping("/expenses/{expenseId}")
    public ResponseEntity<Void> deleteExpense(@PathVariable Integer expenseId) {
        expenseRepository.deleteById(expenseId);
        return ResponseEntity.noContent().build();
    }
}
