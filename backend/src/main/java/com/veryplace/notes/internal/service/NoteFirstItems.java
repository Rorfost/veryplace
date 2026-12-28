package com.veryplace.notes.internal.service;

import com.veryplace.account.TableFirstItems;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
class NoteFirstItems extends TableFirstItems {

    NoteFirstItems(JdbcClient jdbc) {
        super(jdbc, "notes");
    }
}
