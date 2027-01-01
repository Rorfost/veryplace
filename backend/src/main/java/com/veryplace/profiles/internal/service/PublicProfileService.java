package com.veryplace.profiles.internal.service;

import com.veryplace.account.AccountService;
import com.veryplace.account.Person;
import com.veryplace.account.PublicPhotos;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.profiles.ProfileNotFoundException;
import com.veryplace.profiles.PublicPeople;
import com.veryplace.profiles.PublicPerson;
import com.veryplace.profiles.internal.persistence.Profile;
import com.veryplace.profiles.internal.persistence.ProfileLink;
import com.veryplace.profiles.internal.persistence.ProfileRepository;
import com.veryplace.sharing.SharedWebsites;
import java.io.InputStream;
import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Shows pages to everybody. Never add the email address of the account, or anything else that the user did not put there.
 *
 * <p>Do not call it inside a transaction, because it can ask Google about websites.
 */
@Service
@RequiredArgsConstructor
public class PublicProfileService implements PublicPeople {

    /** High enough for a college, where many people share one network. */
    private static final RateLimit UNKNOWN_PROFILES = new RateLimit("unknown-profile", 100, Duration.ofMinutes(10));

    private static final RateLimit PHOTOS_PER_HOUR = new RateLimit("profile-photo", 600, Duration.ofHours(1));

    private static final String OUR_NAME = "veryplace";

    private final ProfileRepository profiles;
    private final ThingsOnProfile things;
    private final AccountService accounts;
    private final PublicPhotos photos;
    private final SharedWebsites websites;
    private final RateLimiter rateLimiter;

    /**
     * @param username the current one or an old one, in any letter case
     * @param visitorAddress the network address, to stop someone who collects usernames
     * @throws ProfileNotFoundException also when the page is off or stopped
     */
    public PublicProfile find(String username, String visitorAddress) {
        UUID accountId = findAccount(username, visitorAddress);
        Person person = accounts.findPeople(List.of(accountId)).get(accountId);
        Profile profile = profiles.find(accountId);

        return new PublicProfile(
                person.username(),
                nameForVisitors(person),
                profile.showsPhoto() ? photos.findCurrent(accountId).orElse(null) : null,
                profile,
                findSafeLinks(accountId),
                things.find(accountId).stream()
                        .filter(thing -> thing.whyHidden() == null)
                        .toList());
    }

    /** Whose page it is, when everybody can see it now. */
    @Override
    public UUID findAccount(String username, String visitorAddress) {
        // Count first. After too many wrong guesses, a right one must not work either.
        rateLimiter.check(UNKNOWN_PROFILES, visitorAddress);

        UUID accountId = findByUsername(username).orElseThrow(ProfileNotFoundException::new);

        rateLimiter.giveBack(UNKNOWN_PROFILES, visitorAddress);

        return accountId;
    }

    @Override
    public Optional<UUID> findByUsername(String username) {
        return accounts.findIdByUsername(username.toLowerCase(Locale.ROOT))
                .filter(id -> profiles.find(id).isVisible())
                // Not deleted or blocked. Without a username, for example after we took it away, the page has no
                // address.
                .filter(id -> accounts.findById(id).isPresent()
                        && accounts.findUsername(id).isPresent());
    }

    @Override
    public Map<UUID, PublicPerson> findAll(Collection<UUID> accountIds) {
        Map<UUID, Profile> visible = profiles.findAll(accountIds).stream()
                .filter(Profile::isVisible)
                .collect(Collectors.toMap(Profile::accountId, Function.identity()));
        Map<UUID, UUID> photoIds = photos.findCurrent(visible.values().stream()
                .filter(Profile::showsPhoto)
                .map(Profile::accountId)
                .toList());

        return accounts.findPeople(visible.keySet()).entrySet().stream()
                .filter(found -> found.getValue().username() != null)
                .collect(Collectors.toMap(
                        Map.Entry::getKey, found -> describe(found.getValue(), photoIds.get(found.getKey()))));
    }

    private static PublicPerson describe(Person person, UUID photoId) {
        return new PublicPerson(person.username(), nameForVisitors(person), photoUrl(person.username(), photoId));
    }

    /** @param photoId {@code null} when the profile shows no photo */
    public static String photoUrl(String username, UUID photoId) {
        return photoId == null ? null : "/api/v1/profiles/%s/photos/%s".formatted(username, photoId);
    }

    /** Nothing after the user turned the page or the photo off. */
    public InputStream openPhoto(String username, UUID photoId, String visitorAddress) {
        UUID accountId = findAccount(username, visitorAddress);
        rateLimiter.check(PHOTOS_PER_HOUR, visitorAddress);

        if (!profiles.find(accountId).showsPhoto()) {
            throw new ProfileNotFoundException();
        }

        return photos.openForEverybody(accountId, photoId).orElseThrow(ProfileNotFoundException::new);
    }

    /** Everybody can choose a name such as "VeryPlace Support". On a page of ours, people would believe it. */
    private static String nameForVisitors(Person person) {
        String letters = person.name().replaceAll("[^\\p{L}\\p{N}]", "").toLowerCase(Locale.ROOT);

        return letters.contains(OUR_NAME) ? person.username() : person.name();
    }

    /** The same rules as for the websites in a shared collection. */
    private List<ProfileLink> findSafeLinks(UUID accountId) {
        List<ProfileLink> links = profiles.findLinks(accountId);
        List<String> addresses = links.stream()
                .filter(ProfileLink::isWebsite)
                .map(ProfileLink::url)
                .toList();

        websites.checkAgain(addresses);
        Set<String> dangerous = websites.findDangerous(addresses);

        return links.stream().filter(link -> !dangerous.contains(link.url())).toList();
    }
}
