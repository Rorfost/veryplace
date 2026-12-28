import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { Toaster } from "@/components/ui/toast";
import { fakeBackend } from "@/test/fake-backend";
import { JobsScreen } from "./jobs-screen";
import type { Job, Jobs } from "./queries";

vi.mock("next/navigation", () => ({ usePathname: () => "/admin/system" }));

const MINUTE = 60 * 1000;

/** Negative minutes are in the future. */
const minutesAgo = (minutes: number) =>
    new Date(Date.now() - minutes * MINUTE).toISOString();

const works: Job = {
    name: "delete-old-files",
    status: "WORKED",
    lastRunAt: minutesAgo(12),
    lastWorkedAt: minutesAgo(12),
    failedItems: 0,
    nextTryAt: null,
};

const accepted = { status: 202 };

const answer = (changes: Partial<Jobs> = {}) => ({
    status: 200,
    body: { jobs: [works], waitingEvents: [], givenUpEvents: [], ...changes },
});

function openJobs() {
    render(
        <>
            <JobsScreen />
            <Toaster />
        </>,
        { wrapper: QueryProvider },
    );

    return userEvent.setup();
}

/** The section with all jobs, without the emails. */
const jobRows = async () =>
    within(
        await screen.findByRole("region", { name: "Background jobs" }),
    ).getAllByRole("listitem");

afterEach(() => vi.useRealTimers());

test("says for each job what it does and how it went", async () => {
    fakeBackend(
        answer({
            jobs: [
                works,
                {
                    ...works,
                    name: "check-space",
                    status: "NEW",
                    lastRunAt: null,
                    lastWorkedAt: null,
                },
                { ...works, name: "tell-the-team", status: "RUNNING" },
            ],
        }),
    );
    openJobs();

    const [files, space, team] = await jobRows();
    expect(files).toHaveTextContent(
        "Empty the trashDeletes files that were in the trash for 30 days, or that their owner deleted forever.Worked 12 minutes ago",
    );
    expect(space).toHaveTextContent("Did not run yet");
    expect(team).toHaveTextContent("Is running now");

    // It cannot start a second time while it runs.
    expect(
        within(team).getByRole("button", { name: "Start now Tell the team" }),
    ).toHaveAttribute("aria-busy", "true");
    expect(screen.queryByText(/a problem/)).not.toBeInTheDocument();
});

test("jobs with a problem come first, with a warning", async () => {
    fakeBackend(
        answer({
            jobs: [
                works,
                {
                    ...works,
                    name: "delete-unused-photos",
                    failedItems: 2,
                    nextTryAt: minutesAgo(-1),
                },
                {
                    ...works,
                    name: "check-space",
                    status: "FAILED",
                    lastRunAt: minutesAgo(5),
                    lastWorkedAt: minutesAgo(125),
                },
                {
                    ...works,
                    name: "delete-old-opens",
                    status: "LATE",
                    lastRunAt: minutesAgo(300),
                    lastWorkedAt: null,
                },
            ],
        }),
    );
    openJobs();

    const [failed, late, photos, files] = await jobRows();
    expect(screen.getByRole("alert")).toHaveTextContent(
        "2 background jobs have a problem",
    );
    expect(failed).toHaveTextContent(
        "Failed 5 minutes ago. Worked for the last time 2 hours ago.",
    );
    expect(late).toHaveTextContent(
        "Did not finish for 3 hours. It never worked.",
    );
    expect(photos).toHaveTextContent(/2 photos did not work\. Next try /);
    expect(files).toHaveTextContent("Empty the trash");
});

test("a job without a text still has a readable name", async () => {
    fakeBackend(answer({ jobs: [{ ...works, name: "count-old-things" }] }));
    openJobs();

    const [job] = await jobRows();
    expect(
        within(job).getByRole("heading", { name: "Count old things" }),
    ).toBeVisible();
});

test("the admin starts a job, and sees when it is done", async () => {
    vi.useFakeTimers({ shouldAdvanceTime: true });
    const requests = fakeBackend(
        answer(),
        accepted,
        answer({ jobs: [{ ...works, status: "RUNNING" }] }),
        answer({ jobs: [{ ...works, lastRunAt: minutesAgo(0) }] }),
        "no answer yet",
    );
    openJobs();
    const user = userEvent.setup({ advanceTimers: vi.advanceTimersByTime });

    await user.click(
        await screen.findByRole("button", {
            name: "Start now Empty the trash",
        }),
    );

    expect(await screen.findByText("Started: Empty the trash")).toBeVisible();
    expect(await screen.findByText("Is running now")).toBeVisible();
    expect(requests[1].path).toBe("/admin/jobs/delete-old-files/runs");

    await vi.advanceTimersByTimeAsync(2_000);
    expect(await screen.findByText("Worked just now")).toBeVisible();
});

test("the page stops looking after half a minute", async () => {
    vi.useFakeTimers({ shouldAdvanceTime: true });
    const requests = fakeBackend(
        answer(),
        accepted,
        ...Array(40).fill(answer()),
    );
    openJobs();
    const user = userEvent.setup({ advanceTimers: vi.advanceTimersByTime });

    // Without a start, it never asks again.
    await screen.findByRole("button", { name: /^Start now/ });
    await vi.advanceTimersByTimeAsync(60_000);
    expect(requests).toHaveLength(1);

    await user.click(screen.getByRole("button", { name: /^Start now/ }));
    await vi.advanceTimersByTimeAsync(40_000);
    const after40Seconds = requests.length;
    expect(after40Seconds).toBeGreaterThan(5);

    await vi.advanceTimersByTimeAsync(60_000);
    expect(requests).toHaveLength(after40Seconds);
});

test("the admin sees when a job did not start", async () => {
    fakeBackend(answer(), "no connection", "no answer yet");
    const user = openJobs();

    await user.click(await screen.findByRole("button", { name: /^Start now/ }));

    expect(
        await screen.findByText("Not started: Empty the trash"),
    ).toBeVisible();
});

test("shows only the kind of a failed email, and tries it again", async () => {
    const waiting: Jobs["waitingEvents"] = [
        {
            kind: "PasswordResetRequested",
            events: 3,
            firstFailedAt: minutesAgo(90),
            tries: 2,
            nextTryAt: minutesAgo(0),
        },
        {
            kind: "SomethingNewHappened",
            events: 1,
            firstFailedAt: minutesAgo(1),
            tries: 1,
            nextTryAt: minutesAgo(-10),
        },
    ];
    const requests = fakeBackend(
        answer({ waitingEvents: waiting }),
        accepted,
        answer(),
        "no answer yet",
    );
    const user = openJobs();

    const emails = within(
        await screen.findByRole("region", { name: "Failed emails" }),
    );
    const [password, unknown] = emails.getAllByRole("listitem");
    expect(password).toHaveTextContent(
        /^Link for a new password3 emails since/,
    );
    expect(password).toHaveTextContent(/tried up to 2 timesNext try soon\.$/);
    expect(unknown).toHaveTextContent(/^Something new happened1 email since/);
    expect(unknown).toHaveTextContent(/tried onceNext try .+ at /);

    await user.click(emails.getByRole("button", { name: "Try again now" }));

    expect(
        await screen.findByText("No email waits for a new try."),
    ).toBeVisible();
    expect(requests[1].path).toBe("/admin/failed-events/tries");
    expect(screen.getByText("We try the emails again")).toBeVisible();
    // The button is gone, so the focus needs a new place.
    await waitFor(() =>
        expect(
            screen.getByRole("heading", { name: "Failed emails" }),
        ).toHaveFocus(),
    );
});

test("shows the emails that nobody will ever get", async () => {
    fakeBackend(
        answer({
            givenUpEvents: [
                {
                    kind: "AnswerWanted",
                    events: 2,
                    lastGivenUpAt: "2026-01-23T10:00:00Z",
                },
            ],
        }),
    );
    openJobs();

    expect(
        await screen.findByRole("heading", {
            name: "Never sent in the last 30 days",
        }),
    ).toBeVisible();
    expect(screen.getByText(/^2 emails, given up 23 January/)).toBeVisible();
    // Nothing waits, so there is nothing to try.
    expect(
        screen.queryByRole("button", { name: "Try again now" }),
    ).not.toBeInTheDocument();
});

test("after a problem, the admin can load the list again", async () => {
    fakeBackend(
        { status: 400, body: { code: "BAD_REQUEST", detail: "Not today." } },
        answer(),
    );
    const user = openJobs();

    expect(await screen.findByText("Not today.")).toBeVisible();
    await user.click(screen.getByRole("button", { name: "Try again" }));

    expect(await jobRows()).toHaveLength(1);
});
