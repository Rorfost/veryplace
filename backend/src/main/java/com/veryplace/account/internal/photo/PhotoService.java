package com.veryplace.account.internal.photo;

import static java.util.stream.Collectors.toMap;

import com.veryplace.account.PhotoViewers;
import com.veryplace.account.PublicPhotos;
import com.veryplace.account.SecurityEventKind;
import com.veryplace.account.errors.UserChangedException;
import com.veryplace.account.errors.UserNotFoundException;
import com.veryplace.account.internal.google.GooglePhotos;
import com.veryplace.account.internal.persistence.AccountEntity;
import com.veryplace.account.internal.persistence.AccountPhotoEntity;
import com.veryplace.account.internal.persistence.AccountPhotoRepository;
import com.veryplace.account.internal.persistence.AccountRepository;
import com.veryplace.account.internal.shared.SecurityHistory;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.storage.FileKey;
import com.veryplace.storage.FileStorage;
import com.veryplace.storage.StorageUsage;
import jakarta.servlet.http.HttpSession;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.Duration;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionOperations;

/**
 * The profile photo of a user. A new one gets a new address, so no browser shows the old one. {@link PhotoCleanup}
 * deletes the old one.
 */
@Service
@RequiredArgsConstructor
public class PhotoService implements StorageUsage, PublicPhotos {

    private static final RateLimit CHANGES_PER_HOUR = new RateLimit("photo-change", 20, Duration.ofHours(1));
    private static final RateLimit GOOGLE_PHOTOS_PER_HOUR = new RateLimit("google-photo", 20, Duration.ofHours(1));

    /** The browser keeps a photo, so nobody needs this many. */
    private static final RateLimit VIEWS_PER_HOUR = new RateLimit("photo-view", 300, Duration.ofHours(1));

    private final AccountRepository accounts;
    private final AccountPhotoRepository photos;
    private final FileStorage storage;
    private final GooglePhotos googlePhotos;
    private final PhotoViewers viewers;
    private final RateLimiter rateLimiter;
    private final TransactionOperations transactions;
    private final SecurityHistory history;
    private final ApplicationEventPublisher events;

    /** False when no storage service is connected. */
    public boolean isOn() {
        return storage.isOn();
    }

    /** The address of the current photo, for our website. Empty when the user has none. */
    @Transactional(readOnly = true)
    public Optional<String> findAddress(UUID accountId) {
        return findCurrent(accountId).map(PhotoService::addressOf);
    }

    /**
     * Saves a new photo and returns its address. It can take seconds, so do not call it inside a transaction.
     *
     * @throws InvalidPhotoException when this is not a picture that we can read
     */
    public String save(UUID accountId, InputStream picture) {
        checkIsOn();
        rateLimiter.check(CHANGES_PER_HOUR, accountId.toString());

        byte[] square = SquarePicture.from(picture);

        // The row comes first. After a crash, we still know the key and can delete the picture.
        AccountPhotoEntity photo = photos.save(new AccountPhotoEntity(FileKey.create(), square.length));
        storage.save(photo.getStorageKey(), new ByteArrayResource(square));
        use(accountId, photo.getId());

        return addressOf(photo.getId());
    }

    /** From now on, nobody can open the photo. */
    public void remove(UUID accountId) {
        use(accountId, null);
    }

    /** For a photo that is against our rules. The job deletes the file later, as always. */
    @Transactional
    public void removeByUs(UUID accountId) {
        AccountEntity account = accounts.findAndLockById(accountId).orElseThrow(UserNotFoundException::new);

        if (account.getPhotoId() == null) {
            throw new UserChangedException();
        }

        account.changePhoto(null);
        history.recordOurChange(accountId, SecurityEventKind.PHOTO_REMOVED);
        events.publishEvent(new PhotoRemoved(accountId));
    }

    /**
     * For the user, and for people who share something with this user. Do not call it inside a transaction, because the
     * content comes from the storage.
     */
    public InputStream open(UUID accountId, UUID photoId) {
        checkIsOn();
        rateLimiter.check(VIEWS_PER_HOUR, accountId.toString());

        AccountPhotoEntity photo = photos.findUserOf(photoId)
                .filter(ownerId -> ownerId.equals(accountId) || viewers.canSeePhotoOf(accountId, ownerId))
                .flatMap(ownerId -> photos.findByIdAndAccountId(photoId, ownerId))
                .orElseThrow(PhotoNotFoundException::new);

        return storage.open(photo.getStorageKey());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UUID> findCurrent(UUID accountId) {
        return accounts.findUsableById(accountId).map(AccountEntity::getPhotoId).filter(_ -> isOn());
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, UUID> findCurrent(Collection<UUID> accountIds) {
        if (!isOn()) {
            return Map.of();
        }

        return accounts.findAllById(accountIds).stream()
                .filter(account -> account.isUsable() && account.getPhotoId() != null)
                .collect(toMap(AccountEntity::getId, AccountEntity::getPhotoId));
    }

    @Override
    public Optional<InputStream> openForEverybody(UUID accountId, UUID photoId) {
        return photos.findByIdAndAccountId(photoId, accountId)
                .filter(_ -> isOn())
                .map(photo -> storage.open(photo.getStorageKey()));
    }

    /** The photo of the Google account, for the user to look at. It saves nothing. */
    byte[] loadFromGoogle(UUID accountId, HttpSession session) {
        checkIsOn();
        rateLimiter.check(GOOGLE_PHOTOS_PER_HOUR, accountId.toString());

        return SquarePicture.from(new ByteArrayInputStream(googlePhotos.download(session)));
    }

    /** Also counts old photos that wait for {@link PhotoCleanup}. */
    @Override
    @Transactional(readOnly = true)
    public long countBytes() {
        return photos.countBytes();
    }

    private void use(UUID accountId, UUID photoId) {
        transactions.executeWithoutResult(
                _ -> accounts.findUsableById(accountId).ifPresent(account -> account.changePhoto(photoId)));
    }

    private void checkIsOn() {
        if (!isOn()) {
            throw new PhotosOffException();
        }
    }

    /** @param photoId {@code null} for a user without a photo. Then the address is empty too */
    public static String addressOf(UUID photoId) {
        return photoId == null ? null : "/api/v1/profile-photos/" + photoId;
    }
}
