package com.veryplace.account.internal.username;

import com.veryplace.account.BannedUsernames;
import com.veryplace.account.errors.UsernameInUseException;
import com.veryplace.account.internal.persistence.BannedUsernameEntity;
import com.veryplace.account.internal.persistence.BannedUsernameRepository;
import com.veryplace.account.internal.persistence.UsernameRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class DefaultBannedUsernames implements BannedUsernames {

    private static final int MAX = 500;

    private final BannedUsernameRepository banned;
    private final UsernameRepository usernames;

    @Override
    @Transactional(readOnly = true)
    public List<BannedUsername> findAll() {
        return banned.findByOrderByBannedAtDesc(Limit.of(MAX)).stream()
                .map(entry -> new BannedUsername(entry.getUsername(), entry.getBannedAt()))
                .toList();
    }

    @Override
    @Transactional
    public void ban(String username) {
        if (usernames.existsById(username)) {
            throw new UsernameInUseException();
        }

        if (!banned.existsById(username)) {
            banned.save(new BannedUsernameEntity(username));
        }
    }

    @Override
    @Transactional
    public void allow(String username) {
        banned.deleteById(username);
    }
}
