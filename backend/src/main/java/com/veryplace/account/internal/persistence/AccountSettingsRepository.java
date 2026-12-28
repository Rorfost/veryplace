package com.veryplace.account.internal.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** An account without a row has not chosen anything yet. */
public interface AccountSettingsRepository extends JpaRepository<AccountSettingsEntity, UUID> {}
