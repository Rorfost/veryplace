package com.veryplace.profiles.internal.service;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.veryplace.profiles.ProfileDirectory;
import com.veryplace.profiles.ProfileState;
import com.veryplace.profiles.internal.persistence.Profile;
import com.veryplace.profiles.internal.persistence.ProfileRepository;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class DefaultProfileDirectory implements ProfileDirectory {

    private final ProfileRepository profiles;

    @Override
    public Map<UUID, ProfileState> findAll(Collection<UUID> accountIds) {
        Map<UUID, ProfileState> saved = profiles.findAll(accountIds).stream()
                .collect(toMap(Profile::accountId, DefaultProfileDirectory::toState));

        return accountIds.stream()
                .distinct()
                .collect(toMap(identity(), id -> saved.getOrDefault(id, ProfileState.PRIVATE)));
    }

    private static ProfileState toState(Profile profile) {
        return new ProfileState(
                profile.isVisible(), profile.isVisible() && profile.showsPhoto(), profile.blockReason());
    }
}
