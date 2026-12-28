import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { fakeBackend } from "@/test/fake-backend";
import { someUser } from "@/test/some-user";
import { HistoryScreen } from "./history-screen";
import type { AdminAction } from "./queries";

vi.mock("next/navigation", () => ({
    usePathname: () => "/admin/users/history",
}));

const someAction: AdminAction = {
    id: "action-1",
    kind: "USER_BLOCKED",
    admin: { ...someUser, id: "admin", username: "raj" },
    user: { ...someUser, status: "BLOCKED" },
    reason: "SPAM",
    note: "300 links in one day",
    username: null,
    job: null,
    reportCaseId: null,
    createdAt: new Date().toISOString(),
};

const page = (...items: AdminAction[]) => ({
    status: 200,
    body: { items, nextCursor: null },
});

function openHistory() {
    render(<HistoryScreen />, { wrapper: QueryProvider });

    return userEvent.setup();
}

const rows = async () =>
    within(await screen.findByRole("list")).getAllByRole("listitem");

test("says who did what, when and why", async () => {
    const requests = fakeBackend(page(someAction));
    openHistory();

    const [row] = await rows();
    // The status of today would be confusing here, because it was different then.
    expect(row).toHaveTextContent(/^Blocked asha\s*Reason/);
    expect(row).toHaveTextContent("Reason: Spam");
    expect(row).toHaveTextContent("300 links in one day");
    expect(row).toHaveTextContent(/raj, today at/);
    expect(within(row).getByRole("link", { name: "asha" })).toHaveAttribute(
        "href",
        "/admin/users/user-1",
    );

    expect(requests[0].path).toBe("/admin/actions?group=CHANGES");
    expect(screen.getByRole("link", { name: "History" })).toHaveAttribute(
        "aria-current",
        "page",
    );
});

test("shows a decision about a report, a username and a removed account", async () => {
    const less = { ...someAction, reason: null, note: null };
    fakeBackend(
        page(
            {
                ...less,
                id: "1",
                kind: "ITEM_TURNED_OFF",
                user: null,
                reportCaseId: "case-1",
            },
            {
                ...less,
                id: "2",
                kind: "USERNAME_REMOVED",
                username: "bad_word",
            },
            { ...less, id: "3", kind: "USER_DELETED", user: null, admin: null },
        ),
    );
    openHistory();

    const [report, username, removed] = await rows();
    expect(report).toHaveTextContent(
        "Turned off a link of somebody without an account",
    );
    expect(
        within(report).getByRole("link", { name: "Show the report" }),
    ).toHaveAttribute("href", "/admin/reports/case-1");
    expect(username).toHaveTextContent("Username: bad_word");
    expect(removed).toHaveTextContent(
        "Deleted the account of somebody whose account is gone",
    );
    expect(removed).toHaveTextContent("A removed account, today at");
});

test("shows what the admin started, which is about no user", async () => {
    const less = { ...someAction, user: null, reason: null, note: null };
    fakeBackend(
        page(
            {
                ...less,
                id: "1",
                kind: "JOB_STARTED",
                job: "delete-old-files",
            },
            { ...less, id: "2", kind: "FAILED_EVENTS_TRIED" },
        ),
    );
    openHistory();

    const [job, emails] = await rows();
    expect(job).toHaveTextContent(
        /^Started the background job “Empty the trash”raj, today at/,
    );
    expect(emails).toHaveTextContent(
        /^Tried the failed emails again\s*raj, today at/,
    );
});

test("the pages that the admin opened have their own list", async () => {
    const requests = fakeBackend(
        page(),
        page({
            ...someAction,
            kind: "USER_OPENED",
            user: someUser,
            reason: null,
            note: null,
        }),
    );
    const user = openHistory();

    expect(
        await screen.findByText(/^You did not change anything yet/),
    ).toBeVisible();
    await user.click(screen.getByRole("radio", { name: "Opened pages" }));

    const [row] = await rows();
    expect(row).toHaveTextContent("Opened the page of asha");
    expect(requests[1].path).toBe("/admin/actions?group=VIEWS");
});
