package com.veryplace.common;

import jakarta.servlet.http.HttpServletRequest;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Arrays;

/** The network (IP) address that a request comes from. Many people can share one, for example in a college. */
public final class ClientAddress {

    private static final int IPV6_BYTES = 16;
    private static final int IPV6_NETWORK_BYTES = 8;

    private ClientAddress() {}

    /**
     * An IPv6 address is cut to its first half. One home gets a huge number of these addresses, and the first half is
     * the same for all of them.
     */
    public static String of(HttpServletRequest request) {
        String address = request.getRemoteAddr();

        try {
            return InetAddress.ofLiteral(address) instanceof Inet6Address ipv6 ? networkOf(ipv6) : address;
        } catch (IllegalArgumentException exception) {
            // Not a normal address. It can still be counted as it is.
            return address;
        }
    }

    private static String networkOf(Inet6Address address) {
        byte[] network = Arrays.copyOf(Arrays.copyOf(address.getAddress(), IPV6_NETWORK_BYTES), IPV6_BYTES);

        try {
            return InetAddress.getByAddress(network).getHostAddress() + "/64";
        } catch (UnknownHostException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
