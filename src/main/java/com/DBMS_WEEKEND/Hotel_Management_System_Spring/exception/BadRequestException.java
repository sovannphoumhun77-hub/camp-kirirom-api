package com.DBMS_WEEKEND.Hotel_Management_System_Spring.exception;

public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
