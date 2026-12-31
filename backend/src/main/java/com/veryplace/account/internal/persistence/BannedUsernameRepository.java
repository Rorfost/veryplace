package com.veryplace.account.internal.persistence;

import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface BannedUsernameRepository extends JpaRepository<BannedUsernameEntity, String> {

    List<BannedUsernameEntity> findByOrderByBannedAtDesc(Limit limit);

    @Query("SELECT b.username FROM BannedUsernameEntity b WHERE b.username IN :usernames")
    List<String> findBanned(Collection<String> usernames);
}
