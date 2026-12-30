package com.veryplace.profiles.internal.service;

import com.veryplace.account.AccountService;
import com.veryplace.common.FrontendProperties;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.profiles.ProfileNotFoundException;
import com.veryplace.profiles.internal.persistence.ProfileLink;
import com.veryplace.profiles.internal.persistence.ProfileRepository;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** What users decide about their own page. */
@Service
@RequiredArgsConstructor
public class MyProfileService {

    private static final RateLimit CHANGES_PER_HOUR = new RateLimit("profile-change", 200, Duration.ofHours(1));

    private final ProfileRepository profiles;
    private final ThingsOnProfile things;
    private final AccountService accounts;
    private final FrontendProperties frontend;
    private final RateLimiter rateLimiter;

    /** Call it before every change, and before a transaction starts. */
    public void checkChangeLimit(UUID accountId) {
        rateLimiter.check(CHANGES_PER_HOUR, accountId.toString());
    }

    @Transactional(readOnly = true)
    public MyProfile find(UUID accountId) {
        return new MyProfile(profiles.find(accountId), profiles.findLinks(accountId), things.find(accountId));
    }

    @Transactional
    public void change(UUID accountId, ProfileChanges changes) {
        profiles.save(changes.applyTo(profiles.findAndLock(accountId)));
    }

    /** @param typed the addresses as the user typed them. They take the place of all links before */
    @Transactional
    public void changeLinks(UUID accountId, List<ProfileLink> typed) {
        List<ProfileLink> links = typed.stream()
                .map(link -> new ProfileLink(
                        LinkAddresses.read(link.url()).orElseThrow(InvalidProfileLinkException::new), link.label()))
                .toList();

        profiles.findAndLock(accountId);
        profiles.saveLinks(accountId, links);
    }

    /** The address of the page for the QR code. It has the current username. */
    @Transactional(readOnly = true)
    public String findUrl(UUID accountId) {
        return accounts.findUsername(accountId)
                .map(ProfilePath::of)
                .map(frontend::addressOf)
                .orElseThrow(ProfileNotFoundException::new);
    }
}
