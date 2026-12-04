package com.DBMS_WEEKEND.Hotel_Management_System_Spring.repository;

import com.DBMS_WEEKEND.Hotel_Management_System_Spring.model.ResortExpense;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ResortExpenseRepository extends JpaRepository<ResortExpense, Integer> {
    List<ResortExpense> findAllByOrderByExpenseDateDescExpenseIdDesc();
}
