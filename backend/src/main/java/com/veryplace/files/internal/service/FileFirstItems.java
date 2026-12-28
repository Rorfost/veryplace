package com.veryplace.files.internal.service;

import com.veryplace.account.TableFirstItems;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
class FileFirstItems extends TableFirstItems {

    FileFirstItems(JdbcClient jdbc) {
        super(jdbc, "files");
    }
}
