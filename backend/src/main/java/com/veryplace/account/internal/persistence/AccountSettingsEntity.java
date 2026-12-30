package com.veryplace.account.internal.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.ZoneId;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** One row in the account_settings table. A setting is empty until the user chooses something. */
@Entity
@Table(name = "account_settings")
@Getter
// Only for Hibernate.
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AccountSettingsEntity {

    @Id
    private UUID accountId;

    @Enumerated(EnumType.STRING)
    private Theme theme;

    private ZoneId timeZone;

    /** Shows the pages for developers. It gives no other right. */
    private boolean developerMode;

    public AccountSettingsEntity(UUID accountId) {
        this.accountId = accountId;
    }

    public void chooseTheme(Theme theme) {
        this.theme = theme;
    }

    public void changeDeveloperMode(boolean isOn) {
        this.developerMode = isOn;
    }

    public void chooseTimeZone(ZoneId timeZone) {
        this.timeZone = timeZone;
    }
}
