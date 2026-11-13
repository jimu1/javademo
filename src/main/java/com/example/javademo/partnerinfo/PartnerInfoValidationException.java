package com.example.javademo.partnerinfo;

/** Invalid input for the partner info query API. Maps to HTTP 400. */
public class PartnerInfoValidationException extends RuntimeException {

    public PartnerInfoValidationException(String message) {
        super(message);
    }
}
