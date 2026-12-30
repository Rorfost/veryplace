package com.veryplace.votes.internal.service;

import com.veryplace.common.BackgroundJob;
import com.veryplace.common.DueWork;
import com.veryplace.notification.Notification;
import com.veryplace.notification.NotificationKind;
import com.veryplace.notification.Notifications;
import com.veryplace.votes.internal.persistence.Vote;
import com.veryplace.votes.internal.persistence.VoteRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Ends votes in time, and sends the few emails about them. */
@Component
@RequiredArgsConstructor
class VoteJobs {

    private static final String END = "end-votes";
    private static final String TELL = "send-vote-results";
    private static final String REMIND = "send-vote-reminders";
    private static final int AT_ONCE = 500;

    private final VoteRepository votes;
    private final VoteService service;
    private final VoteViews views;
    private final Notifications notifications;
    private final DueWork dueWork;

    @BackgroundJob(value = END, everyMinutes = 5)
    void endVotes() {
        dueWork.run(END, votes.findToEnd(Instant.now(), AT_ONCE), service::endInTime);
    }

    @BackgroundJob(value = TELL, everyMinutes = 10)
    void tellOwners() {
        dueWork.run(TELL, votes.findOwnersToTell(AT_ONCE), this::tell);
    }

    private void tell(UUID ownerId) {
        List<Vote> ended = votes.findEndedOf(ownerId);
        List<Notification.Item> items = ended.stream()
                .map(vote -> new Notification.Item(vote.id(), vote.endedAt(), describe(vote), null, pathOf(vote)))
                .toList();

        if (items.isEmpty() || notifications.send(new Notification(ownerId, NotificationKind.VOTE_ENDED, items))) {
            votes.markAsTold(ended.stream().map(Vote::id).toList());
        }
    }

    /** Without the question, because an editor can write it, and our email account keeps a copy of every email. */
    private String describe(Vote vote) {
        int voters = vote.voters() == null ? views.findCounting(vote).size() : vote.voters();

        return voters == 1 ? "1 person voted." : "%d people voted.".formatted(voters);
    }

    @BackgroundJob(value = REMIND, everyMinutes = 1)
    void remind() {
        dueWork.run(REMIND, votes.findToRemind(AT_ONCE), this::remind);
    }

    private void remind(UUID voteId) {
        Vote vote = votes.find(voteId).orElse(null);

        if (vote == null) {
            return;
        }

        // Before the emails, so nobody ever gets a second one. A person who gets none sees the vote in the collection.
        votes.finishReminders(voteId);
        views.findMissingAccounts(vote, views.findCounting(vote))
                .forEach(accountId -> notifications.send(new Notification(
                        accountId,
                        NotificationKind.VOTE_REMINDER,
                        List.of(new Notification.Item(
                                voteId, vote.remindedAt(), "Your vote is missing.", null, pathOf(vote))))));
    }

    private static String pathOf(Vote vote) {
        return "/collections/" + vote.collectionId();
    }
}
