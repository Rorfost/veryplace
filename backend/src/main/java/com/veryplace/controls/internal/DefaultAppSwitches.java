package com.veryplace.controls.internal;

import com.veryplace.controls.AppSwitch;
import com.veryplace.controls.AppSwitches;
import com.veryplace.controls.SwitchedOffException;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

/** Asks the database each time, so a change counts at once in every copy of the backend. */
@Service
@RequiredArgsConstructor
class DefaultAppSwitches implements AppSwitches {

    private final JdbcClient jdbc;

    @Override
    public boolean isOn(AppSwitch part) {
        return jdbc.sql("SELECT NOT EXISTS (SELECT 1 FROM switched_off WHERE name = ?)")
                .param(part.name())
                .query(Boolean.class)
                .single();
    }

    @Override
    public void check(AppSwitch part) {
        if (!isOn(part)) {
            throw new SwitchedOffException();
        }
    }

    @Override
    public void change(AppSwitch part, boolean isOn) {
        String change = isOn
                ? "DELETE FROM switched_off WHERE name = ?"
                : "INSERT INTO switched_off (name) VALUES (?) ON CONFLICT DO NOTHING";

        jdbc.sql(change).param(part.name()).update();
    }
}
