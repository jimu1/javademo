package com.example.javademo.diagnosis;

public class PartnerNotFoundException extends RuntimeException {

    public PartnerNotFoundException(long id) {
        super("Partner not found: " + id);
    }
}
