package com.veryplace.admin.internal.users;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.veryplace.account.User;
import com.veryplace.account.UserDetails;
import com.veryplace.account.UserDirectory;
import com.veryplace.account.UserPage;
import com.veryplace.account.UserStatus;
import com.veryplace.bookmarks.BookmarkStatistics;
import com.veryplace.common.LoginSessions;
import com.veryplace.files.FileStatistics;
import com.veryplace.files.FileTotals;
import com.veryplace.notes.NoteStatistics;
import com.veryplace.profiles.ProfileDirectory;
import com.veryplace.profiles.ProfileState;
import com.veryplace.sharing.SharingStatistics;
import com.veryplace.sharing.SharingTotals;
import com.veryplace.tasks.TaskStatistics;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Puts together what the modules know about users. Each module gives only numbers, and nothing private. */
@Service
@RequiredArgsConstructor
class UserService {

    /** The same time as on the start page of the admin area. */
    private static final Duration NEW = Duration.ofDays(7);

    private static final int TOP_USERS = 50;

    private final UserDirectory users;
    private final SharingStatistics sharing;
    private final FileStatistics files;
    private final NoteStatistics notes;
    private final TaskStatistics tasks;
    private final BookmarkStatistics bookmarks;
    private final LoginSessions sessions;
    private final ProfileDirectory profiles;
    private final UserPhotos photos;

    UsersResponse findPage(UserStatus status, String search, UUID cursor) {
        UserPage page = users.findPage(status, search, cursor);

        return new UsersResponse(addNumbers(page.users()), page.nextCursor());
    }

    List<UserRowResponse> findTopUsers(TopUsersBy by) {
        List<UUID> accountIds = switch (by) {
            case SPACE -> files.findLargestUsers(TOP_USERS);
            case OPENS -> sharing.findMostOpenedUsers(TOP_USERS);
        };

        return addNumbers(users.findAll(accountIds));
    }

    /** @param adminId who looks at it. Nobody can use the actions for the own account */
    UserDetailsResponse find(UUID adminId, UUID accountId, HttpServletRequest request) {
        UserDetails account = users.find(accountId);
        ProfileState profile = profiles.findAll(List.of(accountId)).get(accountId);

        List<UserDeviceResponse> devices = sessions.findAll(accountId, request).stream()
                .map(UserDeviceResponse::from)
                .toList();

        List<UserAction> possibleActions =
                accountId.equals(adminId) ? List.of() : PossibleActions.find(account, profile, !devices.isEmpty());

        return new UserDetailsResponse(
                account,
                photos.findProfiles(List.of(accountId)).get(accountId),
                devices,
                sharing.countOf(accountId, Instant.now().minus(NEW)),
                files.countOf(accountId),
                notes.countOf(accountId),
                tasks.countOf(accountId),
                bookmarks.countOf(accountId),
                possibleActions);
    }

    /** Asks each module only one time for all users of the list. */
    private List<UserRowResponse> addNumbers(List<User> found) {
        List<UUID> accountIds = found.stream().map(User::id).toList();

        Map<UUID, SharingTotals> shared =
                sharing.countTotals(accountIds).stream().collect(toMap(SharingTotals::accountId, identity()));
        Map<UUID, UserProfileResponse> shown = photos.findProfiles(accountIds);
        Map<UUID, FileTotals> stored =
                files.countTotals(accountIds).stream().collect(toMap(FileTotals::accountId, identity()));

        return found.stream()
                .map(user -> toRow(user, shown.get(user.id()), shared.get(user.id()), stored.get(user.id())))
                .toList();
    }

    /** @param shared empty when the user shares nothing. The same is true for files */
    private static UserRowResponse toRow(
            User user, UserProfileResponse profile, SharingTotals shared, FileTotals stored) {
        return new UserRowResponse(
                user,
                profile,
                shared == null ? 0 : shared.items(),
                shared == null ? 0 : shared.opens(),
                stored == null ? 0 : stored.files(),
                stored == null ? 0 : stored.usedBytes());
    }
}
