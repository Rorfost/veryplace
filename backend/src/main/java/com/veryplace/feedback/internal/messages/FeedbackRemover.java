package com.veryplace.feedback.internal.messages;

import com.veryplace.account.TableRemover;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Only messages to us. Reports about shared content stay for one year, because they protect other people. */
@Component
class FeedbackRemover extends TableRemover {

    FeedbackRemover(JdbcClient jdbc) {
        super(jdbc, "feedback");
    }
}
