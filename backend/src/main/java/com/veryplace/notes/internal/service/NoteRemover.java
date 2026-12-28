package com.veryplace.notes.internal.service;

import com.veryplace.account.TableRemover;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
class NoteRemover extends TableRemover {

    NoteRemover(JdbcClient jdbc) {
        super(jdbc, "notes", "note_folders");
    }
}
