package com.veryplace.admin.internal.history;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.veryplace.account.User;
import com.veryplace.account.UserDirectory;
import com.veryplace.common.BackgroundJob;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Remembers for one year what the admin did. There is no way in the app to change or delete an entry earlier. */
@Service
@RequiredArgsConstructor
public class AdminHistory {

    private static final Duration KEPT_FOR = Duration.ofDays(365);

    /** The page of a user loads again and again. One entry is enough for that. */
    private static final Duration ONE_VISIT = Duration.ofHours(1);

    private static final int PAGE_SIZE = 20;

    /** Later than every ID that we give, because our IDs start with the time. */
    private static final UUID NO_CURSOR = new UUID(-1, -1);

    private final AdminActionRepository actions;
    private final UserDirectory users;

    /** Works only inside the transaction of the change. Then both are saved, or none of them. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(AdminAction action) {
        actions.save(new AdminActionEntity(action));
    }

    /**
     * The admin starts work that runs in the background. So this has its own transaction, and comes before the start.
     *
     * @param job {@code null} when it is not about one job
     */
    @Transactional
    public void recordStarted(UUID adminId, AdminActionKind kind, String job) {
        record(AdminAction.aboutJobs(adminId, kind, job));
    }

    /** The admin looked at the page of a user. The own page does not count. */
    @Transactional
    public void recordOpened(UUID adminId, UUID accountId) {
        if (accountId.equals(adminId)) {
            return;
        }

        AdminActionKind kind = AdminActionKind.USER_OPENED;
        Instant visitStart = Instant.now().minus(ONE_VISIT);

        if (!actions.existsByAdminIdAndAccountIdAndKindAndCreatedAtAfter(adminId, accountId, kind, visitStart)) {
            record(AdminAction.aboutUser(adminId, kind, accountId, null, null, null));
        }
    }

    /**
     * The newest is first.
     *
     * @param accountId {@code null} for all users
     * @param cursor the last entry of the page before, or {@code null} for the first page
     */
    @Transactional(readOnly = true)
    AdminActionsResponse findPage(AdminActionGroup group, UUID accountId, UUID cursor) {
        UUID before = cursor == null ? NO_CURSOR : cursor;
        // One more than we show, so we know if there is another page.
        Limit limit = Limit.of(PAGE_SIZE + 1);

        List<AdminActionEntity> found = accountId == null
                ? actions.findByKindInAndIdLessThanOrderByIdDesc(group.kinds(), before, limit)
                : actions.findByAccountIdAndKindInAndIdLessThanOrderByIdDesc(accountId, group.kinds(), before, limit);

        List<AdminActionResponse> page =
                describeAll(found.stream().limit(PAGE_SIZE).toList());
        UUID nextCursor = found.size() > PAGE_SIZE ? page.getLast().id() : null;

        return new AdminActionsResponse(page, nextCursor);
    }

    /** Runs in every copy of the backend. */
    @BackgroundJob("delete-old-admin-history")
    @Transactional
    public void deleteOld() {
        actions.deleteOlderThan(Instant.now().minus(KEPT_FOR));
    }

    /** Asks for all users of the page only one time. */
    private List<AdminActionResponse> describeAll(List<AdminActionEntity> found) {
        List<UUID> accountIds = found.stream()
                .flatMap(action -> Stream.of(action.getAdminId(), action.getAccountId()))
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        Map<UUID, User> people = users.findAll(accountIds).stream().collect(toMap(User::id, identity()));

        return found.stream()
                .map(action -> new AdminActionResponse(
                        action.getId(),
                        action.getKind(),
                        people.get(action.getAdminId()),
                        people.get(action.getAccountId()),
                        action.getReason(),
                        action.getNote(),
                        action.getUsername(),
                        action.getReportCaseId(),
                        action.getJob(),
                        action.getCreatedAt()))
                .toList();
    }
}
