package com.veryplace.sharing.internal.persistence;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.SqlArrayValue;
import org.springframework.stereotype.Repository;

/** What we know about websites in shared collections. A hash is a text with 64 letters here. */
@Repository
@RequiredArgsConstructor
public class WebsiteCheckRepository {

    private static final String IS_ONE_OF_THEM = "address_hash IN (SELECT decode(hash, 'hex') FROM unnest(?) AS hash)";

    private final JdbcClient jdbc;

    /** The ones that nobody needs to check now. */
    public Set<String> findKnown(Collection<String> hashes, Instant now) {
        return jdbc.sql("SELECT encode(address_hash, 'hex') FROM website_checks WHERE %s AND check_again_at > ?"
                        .formatted(IS_ONE_OF_THEM))
                .params(inDatabase(hashes), now.atOffset(ZoneOffset.UTC))
                .query(String.class)
                .set();
    }

    public Set<String> findDangerous(Collection<String> hashes) {
        return jdbc.sql("SELECT encode(address_hash, 'hex') FROM website_checks WHERE %s AND is_dangerous"
                        .formatted(IS_ONE_OF_THEM))
                .param(inDatabase(hashes))
                .query(String.class)
                .set();
    }

    public void save(String hash, boolean isDangerous, Instant checkAgainAt) {
        jdbc.sql("""
                        INSERT INTO website_checks (address_hash, is_dangerous, check_again_at)
                        VALUES (decode(?, 'hex'), ?, ?)
                        ON CONFLICT (address_hash) DO UPDATE
                        SET is_dangerous = excluded.is_dangerous, check_again_at = excluded.check_again_at
                        """)
                .params(hash, isDangerous, checkAgainAt.atOffset(ZoneOffset.UTC))
                .update();
    }

    /** We got no answer. What we knew before still counts. */
    public void pause(String hash, Instant until) {
        jdbc.sql("""
                        INSERT INTO website_checks (address_hash, is_dangerous, check_again_at)
                        VALUES (decode(?, 'hex'), FALSE, ?)
                        ON CONFLICT (address_hash) DO UPDATE SET check_again_at = excluded.check_again_at
                        """).params(hash, until.atOffset(ZoneOffset.UTC)).update();
    }

    public void deleteOlderThan(Instant time) {
        jdbc.sql("DELETE FROM website_checks WHERE check_again_at < ?")
                .param(time.atOffset(ZoneOffset.UTC))
                .update();
    }

    private static SqlArrayValue inDatabase(Collection<String> hashes) {
        return new SqlArrayValue("text", hashes.toArray());
    }
}
