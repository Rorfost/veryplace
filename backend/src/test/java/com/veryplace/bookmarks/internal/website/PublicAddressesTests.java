package com.veryplace.bookmarks.internal.website;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.InetAddress;
import java.net.UnknownHostException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PublicAddressesTests {

    @ParameterizedTest
    @ValueSource(strings = {"93.184.215.14", "8.8.8.8", "172.32.0.1", "100.128.0.1", "2606:4700:4700::1111", "2a00::1"})
    void acceptsTheInternet(String address) throws UnknownHostException {
        assertThat(PublicAddresses.isPublic(InetAddress.getByName(address))).isTrue();
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "127.0.0.1",
                "127.8.8.8",
                "0.0.0.0",
                "10.1.2.3",
                "172.16.0.1",
                "172.31.255.255",
                "192.168.1.1",
                // The secrets of many cloud servers.
                "169.254.169.254",
                "100.64.0.1",
                "198.18.0.1",
                "224.0.0.1",
                "255.255.255.255",
                "::",
                "::1",
                "fe80::1",
                "fc00::1",
                "fd00:ec2::254",
                "ff02::1",
                // Private IPv4 addresses inside IPv6.
                "::ffff:127.0.0.1",
                "::127.0.0.1",
                "64:ff9b::a9fe:a9fe",
                "2002:7f00:1::",
                "2001:0:4136:e378:8000:63bf:3fff:fdd2",
                "2001:db8::1"
            })
    void refusesEverythingElse(String address) throws UnknownHostException {
        assertThat(PublicAddresses.isPublic(InetAddress.getByName(address))).isFalse();
    }

    @Test
    void usesOnlyThePublicOnesOfADomain() throws UnknownHostException {
        InetAddress privateOne = InetAddress.getByName("10.0.0.1");
        InetAddress publicOne = InetAddress.getByName("8.8.8.8");

        assertThat(new PublicAddresses(_ -> new InetAddress[] {privateOne, publicOne}).resolve("a.example"))
                .containsExactly(publicOne);
        assertThatThrownBy(() -> new PublicAddresses(_ -> new InetAddress[] {privateOne}).resolve("a.example"))
                .isInstanceOf(UnknownHostException.class);
    }
}
