import { toWords } from "./to-words";

type JobText = {
    title: string;
    description: string;
    /** What the job works through, when single ones can fail. */
    thing?: string;
};

/** One text for each job of the backend. */
const jobTexts: Partial<Record<string, JobText>> = {
    "delete-unused-previews": {
        title: "Delete unused small pictures",
        description:
            "Removes the small copy of a picture after nobody has the picture anymore.",
        thing: "picture",
    },
    "tell-followers": {
        title: "Tell people who follow",
        description:
            "Sends one email a day at most to everybody who follows a collection, when something in it is new. It waits when we sent many emails already.",
        thing: "email",
    },
    "answer-reports": {
        title: "Answer reports",
        description: "Tells people what you decided about their report.",
        thing: "email",
    },
    "check-space": {
        title: "Check the space",
        description:
            "Sends the team an email when the files, the traffic or the database reach 80% or 95%.",
    },
    "delete-failed-uploads": {
        title: "Delete failed uploads",
        description: "Removes files whose upload did not finish.",
        thing: "file",
    },
    "delete-old-accounts": {
        title: "Delete old accounts",
        description:
            "Removes accounts with everything in them, 30 days after they were deleted. Also sign-ups that nobody confirmed for 7 days.",
        thing: "account",
    },
    "delete-old-admin-history": {
        title: "Delete the old history",
        description: "Removes what the admin did more than one year ago.",
    },
    "delete-old-bookmarks": {
        title: "Empty the trash of bookmarks",
        description: "Deletes bookmarks that were in the trash for 30 days.",
        thing: "bookmark",
    },
    "delete-old-collection-history": {
        title: "Delete old collection history",
        description:
            "Forgets who added, changed or took out something, after 90 days.",
    },
    "delete-old-collections": {
        title: "Empty the trash of collections",
        description:
            "Deletes collections that were in the trash for 30 days. The things in them stay.",
        thing: "collection",
    },
    "delete-old-downloads": {
        title: "Delete old download links",
        description: "Removes the links for downloads that ended.",
    },
    "delete-old-email-changes": {
        title: "Delete old email changes",
        description:
            "Removes the email addresses of a change when its link does not work anymore.",
    },
    "delete-old-feedback": {
        title: "Delete old feedback",
        description: "Removes messages from users after one year.",
    },
    "delete-old-files": {
        title: "Empty the trash",
        description:
            "Deletes files that were in the trash for 30 days, or that their owner deleted forever.",
        thing: "file",
    },
    "delete-old-guest-items": {
        title: "Delete old things without an account",
        description:
            "Removes what people shared without an account, 30 days after it ended.",
    },
    "delete-old-invitations": {
        title: "Delete old invitations",
        description:
            "Forgets the email addresses of invited people who did not come within 30 days.",
    },
    "delete-old-limits": {
        title: "Delete old limits",
        description:
            "Removes the counters that stop too many tries, when their time is over.",
    },
    "delete-old-note-versions": {
        title: "Delete old versions of notes",
        description: "Deletes the older texts of notes after 30 days.",
    },
    "delete-old-notes": {
        title: "Empty the trash of notes",
        description: "Deletes notes that were in the trash for 30 days.",
        thing: "note",
    },
    "delete-old-notifications": {
        title: "Delete old messages",
        description:
            "Forgets which reminders we sent more than 90 days ago. It never knows their words.",
    },
    "delete-old-opens": {
        title: "Delete old opens",
        description:
            "Removes the opens of each day after one year. The total of an item stays.",
    },
    "delete-old-reports": {
        title: "Delete old reports",
        description: "Removes reports after one year.",
    },
    "delete-old-screenshots": {
        title: "Delete old screenshots",
        description: "Removes the pictures of feedback after 90 days.",
        thing: "picture",
    },
    "delete-old-secrets": {
        title: "Delete old secrets",
        description:
            "Removes what is left of a secret, 30 days after it ended.",
    },
    "delete-old-security-history": {
        title: "Delete the old history of users",
        description: "Removes logins and changes of accounts after 90 days.",
    },
    "delete-old-tasks": {
        title: "Empty the trash of tasks",
        description: "Deletes tasks that were in the trash for 30 days.",
        thing: "task",
    },
    "delete-old-tries": {
        title: "Delete old tries",
        description: "Removes notes about failed things that are done now.",
    },
    "delete-old-visits": {
        title: "Forget old visits",
        description:
            "Closes the pages of visitors who opened a link more than a day ago.",
    },
    "delete-old-votes": {
        title: "Empty the trash of votes",
        description: "Deletes votes that were in the trash for 30 days.",
        thing: "vote",
    },
    "delete-old-waiting-things": {
        title: "Delete old waiting things",
        description:
            "Removes what people sent for a collection when its owner did not decide within 30 days.",
        thing: "thing",
    },
    "delete-old-website-checks": {
        title: "Forget old checks of websites",
        description: "Deletes what we learned about websites long ago.",
    },
    "delete-old-work": {
        title: "Delete old work",
        description:
            "Forgets who took something in a collection when the thing is gone.",
    },
    "delete-unused-pictures": {
        title: "Delete unused pictures",
        description: "Removes pictures of notes that no note has anymore.",
    },
    "delete-unused-photos": {
        title: "Delete unused photos",
        description: "Removes profile photos that nobody uses anymore.",
        thing: "photo",
    },
    "empty-expired-secrets": {
        title: "Empty ended secrets",
        description: "Removes the text of a secret when its time is over.",
    },
    "end-votes": {
        title: "End votes",
        description: "Closes votes whose day is over.",
        thing: "vote",
    },
    "handle-failed-events": {
        title: "Try failed emails again",
        description: "Sends emails again that could not go out.",
    },
    "save-daily-numbers": {
        title: "Save the numbers of each day",
        description: "Keeps the totals for the charts.",
    },
    "send-finished-work": {
        title: "Tell owners what is done",
        description: "Sends one email a day to owners who asked for it.",
        thing: "user",
    },
    "send-given-work": {
        title: "Tell people what they got",
        description:
            "Sends one email about everything that somebody gave to a person in the last minutes.",
        thing: "user",
    },
    "send-surprises": {
        title: "Remind of a surprise",
        description:
            "Sends an email to the owner two days before a surprise opens.",
        thing: "collection",
    },
    "send-task-reminders": {
        title: "Send reminders for tasks",
        description: "Sends the emails that users asked for in their tasks.",
        thing: "user",
    },
    "send-vote-reminders": {
        title: "Ask for missing votes",
        description:
            "Sends the reminder that somebody asked for, one time for each vote.",
        thing: "user",
    },
    "send-vote-results": {
        title: "Tell who won",
        description:
            "Sends an email to the person who started a vote when it ended.",
        thing: "vote",
    },
    "send-waiting-things": {
        title: "Tell owners what waits",
        description:
            "Sends one email a day to owners whose collections got new things from other people.",
        thing: "user",
    },
    "send-work-reminders": {
        title: "Send reminders for collections",
        description:
            "Sends the reminders that people set for something they took.",
        thing: "user",
    },
    "tell-the-team": {
        title: "Tell the team",
        description: "Sends the team an email about new reports and feedback.",
    },
};

/** A new job without a text still has a readable name. */
export function jobTextOf(name: string): JobText {
    return jobTexts[name] ?? { title: toWords(name), description: "" };
}
