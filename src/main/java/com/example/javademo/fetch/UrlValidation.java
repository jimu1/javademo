package com.example.javademo.fetch;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;

/**
 * SSRF target validation: only http/https is allowed and every address the host
 * resolves to must be public.
 */
public final class UrlValidation {

    private UrlValidation() {
    }

    public static void validateScheme(String scheme) {
        if (scheme == null || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))) {
            throw new InvalidUrlException("URL scheme must be http or https");
        }
    }

    /**
     * Resolves every A/AAAA record for the host and verifies none of them is a
     * private, loopback, link-local, metadata, multicast or otherwise non-public
     * address. Throws {@link SsrfBlockedException} when the target is refused.
     *
     * <p>This closes the classic SSRF vector for direct fetches. DNS rebinding
     * (an attacker toggling resolution between this check and the connect) is a
     * residual risk; the hardening step is to re-resolve and re-check the address
     * after the socket is established.
     */
    public static void resolveAndCheck(URI uri, boolean allowPrivateAddresses) {
        String host = uri.getHost();
        if (host == null) {
            throw new InvalidUrlException("URL has no host");
        }
        InetAddress[] addresses;
        try {
            addresses = InetAddress.getAllByName(host);
        } catch (UnknownHostException e) {
            throw new InvalidUrlException("Cannot resolve host: " + host);
        }
        if (addresses.length == 0) {
            throw new InvalidUrlException("Cannot resolve host: " + host);
        }
        if (!allowPrivateAddresses) {
            for (InetAddress address : addresses) {
                if (isBlocked(address)) {
                    throw new SsrfBlockedException(
                            "Target resolves to a non-public address: " + address.getHostAddress());
                }
            }
        }
    }

    /** True when the address is one we must never connect to. */
    public static boolean isBlocked(InetAddress address) {
        if (address.isAnyLocalAddress() || address.isLoopbackAddress()
                || address.isLinkLocalAddress() || address.isSiteLocalAddress()
                || address.isMulticastAddress()) {
            return true;
        }
        if (address instanceof Inet4Address) {
            byte[] b = address.getAddress();
            int first = b[0] & 0xFF;
            // 0.0.0.0/8, 127.0.0.0/8 (loopback also flagged above, kept for clarity)
            if (first == 0 || first == 127) {
                return true;
            }
            // 10.0.0.0/8
            if (first == 10) {
                return true;
            }
            // 172.16.0.0/12
            if (first == 172 && (b[1] & 0xF0) == 16) {
                return true;
            }
            // 192.168.0.0/16
            if (first == 192 && b[1] == 168) {
                return true;
            }
            // 169.254.0.0/16 link-local, incl. cloud metadata 169.254.169.254
            if (first == 169 && b[1] == 254) {
                return true;
            }
            // 100.64.0.0/10 CGNAT
            if (first == 100 && (b[1] & 0xC0) == 64) {
                return true;
            }
        }
        if (address instanceof Inet6Address) {
            byte[] b = address.getAddress();
            // fc00::/7 unique local (isSiteLocalAddress only covers deprecated fec0::/10)
            if ((b[0] & 0xFE) == 0xFC) {
                return true;
            }
            // IPv4-mapped ::ffff:a.b.c.d -> re-evaluate as IPv4
            if (isIpv4Mapped(b)) {
                byte[] v4 = {b[12], b[13], b[14], b[15]};
                try {
                    return isBlocked(InetAddress.getByAddress(v4));
                } catch (UnknownHostException e) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isIpv4Mapped(byte[] b) {
        for (int i = 0; i < 10; i++) {
            if (b[i] != 0) {
                return false;
            }
        }
        return b[10] == (byte) 0xFF && b[11] == (byte) 0xFF;
    }
}
