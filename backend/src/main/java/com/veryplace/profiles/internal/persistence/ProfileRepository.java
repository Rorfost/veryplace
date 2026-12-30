package com.veryplace.profiles.internal.persistence;

import com.veryplace.sharing.BlockReason;
import java.sql.Types;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.SqlArrayValue;
import org.springframework.stereotype.Repository;

/** Call {@link #findAndLock} before every change, so two tabs of one user wait for each other. */
@Repository
@RequiredArgsConstructor
public class ProfileRepository {

    private static final String SELECT = """
            SELECT account_id, is_on, about, shows_photo, layout, things_first, block_reason
            FROM profiles WHERE account_id
            """;

    private final JdbcClient jdbc;

    public Profile find(UUID accountId) {
        return findSaved(accountId).orElseGet(() -> Profile.empty(accountId));
    }

    /** Empty when the user never changed anything. */
    public Optional<Profile> findSaved(UUID accountId) {
        return jdbc.sql(SELECT + " = ?").param(accountId).query(Profile.class).optional();
    }

    /** Leaves out users who never changed anything. */
    public List<Profile> findAll(Collection<UUID> accountIds) {
        return jdbc.sql(SELECT + " = ANY(?)")
                .param(new SqlArrayValue("uuid", accountIds.toArray()))
                .query(Profile.class)
                .list();
    }

    /** Also makes the row when it is missing. */
    public Profile findAndLock(UUID accountId) {
        jdbc.sql("INSERT INTO profiles (account_id) VALUES (?) ON CONFLICT DO NOTHING")
                .param(accountId)
                .update();

        return jdbc.sql(SELECT + " = ? FOR UPDATE")
                .param(accountId)
                .query(Profile.class)
                .single();
    }

    /** Everything that the user can decide. */
    public void save(Profile profile) {
        jdbc.sql("""
                        UPDATE profiles
                        SET is_on = ?, about = ?, shows_photo = ?, layout = ?, things_first = ?
                        WHERE account_id = ?
                        """)
                .params(
                        profile.isOn(),
                        profile.about(),
                        profile.showsPhoto(),
                        profile.layout().name(),
                        profile.thingsFirst(),
                        profile.accountId())
                .update();
    }

    /** @param reason {@code null} when VeryPlace does not stop the page anymore */
    public void changeBlock(UUID accountId, BlockReason reason) {
        jdbc.sql("""
                        UPDATE profiles
                        SET block_reason = :reason, blocked_at = CASE WHEN :reason::text IS NULL THEN NULL ELSE now() END
                        WHERE account_id = :accountId
                        """)
                .param("reason", reason == null ? null : reason.name(), Types.VARCHAR)
                .param("accountId", accountId)
                .update();
    }

    /** In the order of the user. */
    public List<ProfileLink> findLinks(UUID accountId) {
        return jdbc.sql("SELECT url, label FROM profile_links WHERE account_id = ? ORDER BY position")
                .param(accountId)
                .query(ProfileLink.class)
                .list();
    }

    /** The new links take the place of all links before. */
    public void saveLinks(UUID accountId, List<ProfileLink> links) {
        jdbc.sql("DELETE FROM profile_links WHERE account_id = ?")
                .param(accountId)
                .update();

        jdbc.sql("""
                        INSERT INTO profile_links (account_id, url, label, position)
                        SELECT ?, url, label, position
                        FROM unnest(?, ?) WITH ORDINALITY AS added (url, label, position)
                        """)
                .params(accountId, texts(links, ProfileLink::url), texts(links, ProfileLink::label))
                .update();
    }

    private static SqlArrayValue texts(List<ProfileLink> links, Function<ProfileLink, String> field) {
        return new SqlArrayValue("text", links.stream().map(field).toArray());
    }

    /** In the order of the user. */
    public List<ProfileThing> findThings(UUID accountId) {
        return jdbc.sql(
                        "SELECT link_id, kind, thing_id FROM profile_things WHERE account_id = ? ORDER BY position, link_id")
                .param(accountId)
                .query(ProfileThing.class)
                .list();
    }

    /** At the end. Changes nothing when it is there already. */
    public void addThing(UUID accountId, ProfileThing thing) {
        jdbc.sql("""
                        INSERT INTO profile_things (account_id, link_id, kind, thing_id, position)
                        SELECT :accountId, :linkId, :kind, :thingId, COALESCE(max(position), 0) + 1
                        FROM profile_things WHERE account_id = :accountId
                        ON CONFLICT DO NOTHING
                        """)
                .param("accountId", accountId)
                .param("linkId", thing.linkId())
                .param("kind", thing.kind().name())
                .param("thingId", thing.thingId())
                .update();
    }

    /** @param linkIds all things of the user, in their new order */
    public void sortThings(UUID accountId, List<UUID> linkIds) {
        jdbc.sql("""
                        UPDATE profile_things t SET position = sorted.position
                        FROM unnest(?) WITH ORDINALITY AS sorted (id, position)
                        WHERE t.account_id = ? AND t.link_id = sorted.id AND t.position <> sorted.position
                        """)
                .params(new SqlArrayValue("uuid", linkIds.toArray()), accountId)
                .update();
    }

    /**
     * @param ids links or things, because either of them can go first
     * @return how many were on the page
     */
    public int deleteThings(UUID accountId, Collection<UUID> ids) {
        return jdbc.sql(
                        "DELETE FROM profile_things WHERE account_id = :accountId AND (link_id = ANY(:ids) OR thing_id = ANY(:ids))")
                .param("accountId", accountId)
                .param("ids", new SqlArrayValue("uuid", ids.toArray()))
                .update();
    }
}
