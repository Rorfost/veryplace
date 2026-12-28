package com.veryplace.sharing.internal.access;

import com.veryplace.account.TableFirstItems;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
class SharedItemFirstItems extends TableFirstItems {

    SharedItemFirstItems(JdbcClient jdbc) {
        super(jdbc, "shared_items");
    }
}
