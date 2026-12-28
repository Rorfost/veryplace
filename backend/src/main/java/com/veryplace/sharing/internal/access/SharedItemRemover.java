package com.veryplace.sharing.internal.access;

import com.veryplace.account.TableRemover;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Also blocked items. The database deletes their content and their numbers together with them. */
@Component
class SharedItemRemover extends TableRemover {

    SharedItemRemover(JdbcClient jdbc) {
        super(jdbc, "shared_items");
    }
}
