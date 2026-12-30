package com.veryplace.notification.internal.persistence;

import com.veryplace.notification.NotificationTopic;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** The emails that a user turned off. */
@Repository
@RequiredArgsConstructor
public class TopicRepository {

    private final JdbcClient jdbc;

    public Set<NotificationTopic> findOff(UUID accountId) {
        return jdbc
                .sql("SELECT topic FROM notification_off WHERE account_id = ?")
                .param(accountId)
                .query(String.class)
                .list()
                .stream()
                .map(NotificationTopic::valueOf)
                .collect(Collectors.toSet());
    }

    /** Does nothing when it is like this already. */
    public void change(UUID accountId, NotificationTopic topic, boolean isOn) {
        String sql = isOn
                ? "DELETE FROM notification_off WHERE account_id = ? AND topic = ?"
                : "INSERT INTO notification_off (account_id, topic) VALUES (?, ?) ON CONFLICT DO NOTHING";
        jdbc.sql(sql).params(accountId, topic.name()).update();
    }
}
