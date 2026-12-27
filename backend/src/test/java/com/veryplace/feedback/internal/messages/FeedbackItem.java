package com.veryplace.feedback.internal.messages;

import com.veryplace.common.Browser;
import com.veryplace.feedback.internal.persistence.FeedbackKind;
import com.veryplace.ownership.PrivateItem;
import java.util.Optional;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.simple.JdbcClient;

@TestComponent
public class FeedbackItem implements PrivateItem {

    private static final String ADDRESS = "/api/v1/feedback/";

    private final FeedbackService feedback;
    private final JdbcClient jdbc;

    FeedbackItem(FeedbackService feedback, JdbcClient jdbc) {
        this.feedback = feedback;
        this.jdbc = jdbc;
    }

    @Override
    public String address() {
        return ADDRESS + "{feedbackId}";
    }

    @Override
    public String create(UUID ownerId) {
        FeedbackRequest request = new FeedbackRequest(FeedbackKind.IDEA, "Hello", "/links", 1280, 720);

        return ADDRESS + feedback.send(ownerId, request, new Browser("Chrome", "Windows"));
    }

    @Override
    public Optional<String> findSaved(String address) {
        UUID id = UUID.fromString(address.substring(ADDRESS.length()));

        return Optional.of(jdbc.sql("SELECT * FROM feedback WHERE id = ?")
                .param(id)
                .query()
                .singleRow()
                .toString());
    }
}
