package com.example.javademo.diagnosis;

import com.example.javademo.fetch.InvalidUrlException;
import com.example.javademo.fetch.UrlValidation;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;

/**
 * Validation rules for admin-maintained partner config. The command is always
 * normalized to a plain argv array so it can be launched directly by
 * {@code ProcessBuilder} with no shell involved.
 */
final class PartnerValidator {

    static final int MAX_NAME_LENGTH = 100;
    static final int MAX_ADDRESS_LENGTH = 500;
    static final int MAX_TOKENS = 50;
    static final int MAX_TOKEN_LENGTH = 200;

    private PartnerValidator() {
    }

    /** Accepts a whitespace-separated command string or a list of argv tokens. */
    static List<String> normalizeCommand(Object raw) {
        if (raw instanceof String s) {
            return tokenize(s);
        }
        if (raw instanceof List<?> list) {
            List<String> tokens = new ArrayList<>(list.size());
            for (Object item : list) {
                if (!(item instanceof String str)) {
                    throw new PartnerValidationException("command must be a string or an array of strings");
                }
                tokens.add(str);
            }
            return tokens;
        }
        throw new PartnerValidationException("command must be a string or an array of strings");
    }

    static List<String> tokenize(String command) {
        List<String> tokens = new ArrayList<>();
        for (String token : command.trim().split("\\s+")) {
            if (!token.isEmpty()) {
                tokens.add(token);
            }
        }
        return tokens;
    }

    static void validate(String name, String address, List<String> command) {
        if (name == null || name.isBlank()) {
            throw new PartnerValidationException("name is required");
        }
        if (name.length() > MAX_NAME_LENGTH) {
            throw new PartnerValidationException("name must be at most " + MAX_NAME_LENGTH + " characters");
        }
        validateAddress(address);
        if (command == null || command.isEmpty()) {
            throw new PartnerValidationException("command must not be empty");
        }
        if (command.size() > MAX_TOKENS) {
            throw new PartnerValidationException("command must have at most " + MAX_TOKENS + " tokens");
        }
        for (String token : command) {
            if (token == null || token.isBlank()) {
                throw new PartnerValidationException("command tokens must not be blank");
            }
            if (token.length() > MAX_TOKEN_LENGTH) {
                throw new PartnerValidationException(
                        "command token too long (max " + MAX_TOKEN_LENGTH + " characters)");
            }
        }
    }

    /**
     * The address must be an http/https URL with a host. Unlike the admin URL
     * fetch feature, no SSRF blocklist is applied here — a partner address is
     * trusted admin config that may legitimately point at an intranet host.
     */
    static void validateAddress(String address) {
        if (address == null || address.isBlank()) {
            throw new PartnerValidationException("address is required");
        }
        if (address.length() > MAX_ADDRESS_LENGTH) {
            throw new PartnerValidationException("address must be at most " + MAX_ADDRESS_LENGTH + " characters");
        }
        URI uri;
        try {
            uri = URI.create(address.trim());
        } catch (IllegalArgumentException e) {
            throw new PartnerValidationException("address must be a valid http/https URL");
        }
        try {
            UrlValidation.validateScheme(uri.getScheme());
        } catch (InvalidUrlException e) {
            throw new PartnerValidationException("address must be a valid http/https URL");
        }
        if (uri.getHost() == null) {
            throw new PartnerValidationException("address must be a valid http/https URL");
        }
    }
}
