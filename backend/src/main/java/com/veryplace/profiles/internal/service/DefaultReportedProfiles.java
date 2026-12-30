package com.veryplace.profiles.internal.service;

import com.veryplace.account.AccountService;
import com.veryplace.profiles.ProfileNotFoundException;
import com.veryplace.profiles.ReportedProfile;
import com.veryplace.profiles.ReportedProfiles;
import com.veryplace.profiles.internal.persistence.Profile;
import com.veryplace.profiles.internal.persistence.ProfileRepository;
import com.veryplace.sharing.BlockReason;
import com.veryplace.sharing.SharedItemStatus;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class DefaultReportedProfiles implements ReportedProfiles {

    private final PublicProfileService publicProfiles;
    private final ProfileRepository profiles;
    private final AccountService accounts;

    @Override
    public ReportedProfile find(String username, String visitorAddress) {
        return find(publicProfiles.findAccount(username, visitorAddress)).orElseThrow(ProfileNotFoundException::new);
    }

    @Override
    public Optional<ReportedProfile> find(UUID accountId) {
        return profiles.findSaved(accountId)
                .map(profile -> new ReportedProfile(
                        accountId,
                        accounts.findUsername(accountId).map(ProfilePath::of).orElse(null),
                        statusOf(profile),
                        profile.blockReason()));
    }

    private SharedItemStatus statusOf(Profile profile) {
        if (profile.blockReason() != null) {
            return SharedItemStatus.BLOCKED;
        }

        // Nobody sees the page of a blocked or a deleted account.
        boolean isOn = profile.isOn() && accounts.findById(profile.accountId()).isPresent();

        return isOn ? SharedItemStatus.ACTIVE : SharedItemStatus.TURNED_OFF;
    }

    @Override
    @Transactional
    public void block(UUID accountId, BlockReason reason) {
        profiles.findAndLock(accountId);
        profiles.changeBlock(accountId, reason);
    }

    @Override
    @Transactional
    public void unblock(UUID accountId) {
        profiles.changeBlock(accountId, null);
    }
}
