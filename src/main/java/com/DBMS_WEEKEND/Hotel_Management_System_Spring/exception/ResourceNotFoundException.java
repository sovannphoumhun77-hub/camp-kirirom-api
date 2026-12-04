package com.DBMS_WEEKEND.Hotel_Management_System_Spring.exception;

public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
