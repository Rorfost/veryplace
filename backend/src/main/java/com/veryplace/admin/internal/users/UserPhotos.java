package com.veryplace.admin.internal.users;

import static java.util.stream.Collectors.toMap;

import com.veryplace.account.PublicPhotos;
import com.veryplace.profiles.ProfileDirectory;
import com.veryplace.profiles.ProfileState;
import java.io.InputStream;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** The photos that the admin may see. These are only the ones on public profiles, because everybody can see them. */
@Component
@RequiredArgsConstructor
class UserPhotos {

    private final PublicPhotos photos;
    private final ProfileDirectory profiles;

    Map<UUID, UserProfileResponse> findProfiles(Collection<UUID> accountIds) {
        Map<UUID, ProfileState> states = profiles.findAll(accountIds);
        List<UUID> withPhoto =
                accountIds.stream().filter(id -> states.get(id).showsPhoto()).toList();
        Map<UUID, UUID> photoIds = photos.findCurrent(withPhoto);

        return states.entrySet().stream()
                .collect(toMap(
                        Map.Entry::getKey,
                        entry -> UserProfileResponse.from(
                                entry.getValue(), addressOf(entry.getKey(), photoIds.get(entry.getKey())))));
    }

    /** Asks again, because the user can make the profile private at any moment. */
    Optional<InputStream> open(UUID accountId, UUID photoId) {
        boolean isShown = profiles.findAll(List.of(accountId)).get(accountId).showsPhoto()
                && photos.findCurrent(accountId).filter(photoId::equals).isPresent();

        return isShown ? photos.openForEverybody(accountId, photoId) : Optional.empty();
    }

    private static String addressOf(UUID accountId, UUID photoId) {
        return photoId == null ? null : "/api/v1/admin/users/%s/photos/%s".formatted(accountId, photoId);
    }
}
