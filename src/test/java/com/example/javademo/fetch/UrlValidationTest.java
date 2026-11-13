package com.example.javademo.fetch;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.InetAddress;
import java.net.URI;
import org.junit.jupiter.api.Test;

class UrlValidationTest {

    @Test
    void blocksLoopback() throws Exception {
        assertTrue(UrlValidation.isBlocked(InetAddress.getByName("127.0.0.1")));
        assertTrue(UrlValidation.isBlocked(InetAddress.getByName("::1")));
    }

    @Test
    void blocksPrivateRanges() throws Exception {
        assertTrue(UrlValidation.isBlocked(InetAddress.getByName("10.0.0.1")));
        assertTrue(UrlValidation.isBlocked(InetAddress.getByName("172.16.0.1")));
        assertTrue(UrlValidation.isBlocked(InetAddress.getByName("172.31.255.254")));
        assertTrue(UrlValidation.isBlocked(InetAddress.getByName("192.168.1.1")));
    }

    @Test
    void blocksLinkLocalAndCloudMetadata() throws Exception {
        assertTrue(UrlValidation.isBlocked(InetAddress.getByName("169.254.169.254")));
        assertTrue(UrlValidation.isBlocked(InetAddress.getByName("169.254.0.1")));
    }

    @Test
    void blocksCgnat() throws Exception {
        assertTrue(UrlValidation.isBlocked(InetAddress.getByName("100.64.0.1")));
        assertTrue(UrlValidation.isBlocked(InetAddress.getByName("100.127.255.254")));
    }

    @Test
    void blocksIpv6SpecialAddresses() throws Exception {
        assertTrue(UrlValidation.isBlocked(InetAddress.getByName("fc00::1"))); // unique local
        assertTrue(UrlValidation.isBlocked(InetAddress.getByName("fd12:3456::1"))); // unique local
        assertTrue(UrlValidation.isBlocked(InetAddress.getByName("fe80::1"))); // link-local
    }

    @Test
    void blocksIpv4MappedLoopback() throws Exception {
        assertTrue(UrlValidation.isBlocked(InetAddress.getByName("::ffff:127.0.0.1")));
    }

    @Test
    void allowsPublicAddress() throws Exception {
        assertFalse(UrlValidation.isBlocked(InetAddress.getByName("93.184.216.34")));
    }

    @Test
    void rejectsNonHttpSchemes() {
        assertThrows(InvalidUrlException.class, () -> UrlValidation.validateScheme("file"));
        assertThrows(InvalidUrlException.class, () -> UrlValidation.validateScheme("ftp"));
    }

    @Test
    void rejectsFileUrlHost() {
        assertThrows(InvalidUrlException.class,
                () -> UrlValidation.resolveAndCheck(URI.create("file:///etc/passwd"), false));
    }

    @Test
    void rejectsHostResolvingToPrivateRange() {
        assertThrows(SsrfBlockedException.class,
                () -> UrlValidation.resolveAndCheck(URI.create("http://10.0.0.1/"), false));
    }
}
