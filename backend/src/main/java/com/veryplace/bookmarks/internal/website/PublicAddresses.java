package com.veryplace.bookmarks.internal.website;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.List;
import java.util.stream.Stream;
import org.apache.hc.client5.http.DnsResolver;
import org.springframework.security.web.util.matcher.IpAddressMatcher;

/**
 * Finds the computer behind a domain, but only when it is on the public internet.
 *
 * <p>A stranger can own a domain that leads to a private address, such as the one of our database. The connection uses
 * exactly the addresses from here. So a domain cannot show us a public address first, and a private one a moment later.
 */
class PublicAddresses implements DnsResolver {

    /** All of the internet with IPv6 is in here. */
    private static final IpAddressMatcher PUBLIC_IPV6 = new IpAddressMatcher("2000::/3");

    /** Private networks and addresses with a special meaning, from the lists of IANA. */
    private static final List<IpAddressMatcher> NOT_PUBLIC = Stream.of(
                    "0.0.0.0/8",
                    "10.0.0.0/8",
                    "100.64.0.0/10",
                    "127.0.0.0/8",
                    "169.254.0.0/16",
                    "172.16.0.0/12",
                    "192.0.0.0/24",
                    "192.0.2.0/24",
                    "192.88.99.0/24",
                    "192.168.0.0/16",
                    "198.18.0.0/15",
                    "198.51.100.0/24",
                    "203.0.113.0/24",
                    "224.0.0.0/4",
                    "240.0.0.0/4",
                    // These can hold a private IPv4 address inside, or are only for examples.
                    "2001::/23",
                    "2001:db8::/32",
                    "2002::/16",
                    "3fff::/20")
            .map(IpAddressMatcher::new)
            .toList();

    private final Lookup lookup;

    PublicAddresses(Lookup lookup) {
        this.lookup = lookup;
    }

    @Override
    public InetAddress[] resolve(String host) throws UnknownHostException {
        InetAddress[] found =
                Stream.of(lookup.find(host)).filter(PublicAddresses::isPublic).toArray(InetAddress[]::new);

        if (found.length == 0) {
            throw new UnknownHostException("This domain has no public address");
        }

        return found;
    }

    @Override
    public String resolveCanonicalHostname(String host) {
        return host;
    }

    static boolean isPublic(InetAddress address) {
        String text = address.getHostAddress();

        if (text.contains(":") && !PUBLIC_IPV6.matches(text)) {
            return false;
        }

        return NOT_PUBLIC.stream().noneMatch(network -> network.matches(text));
    }

    /** Asks the DNS. Tests use their own answers. */
    interface Lookup {

        InetAddress[] find(String host) throws UnknownHostException;
    }
}
