import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { LoginWatcher } from "@/features/account/session/login-watcher";
import { usualAccount } from "@/test/asha";
import { fakeBackend } from "@/test/fake-backend";
import { SecurityActivityScreen } from "./security-activity-screen";

const asha = {
    id: "1",
    name: "Asha",
    email: "asha@example.com",
    username: "asha",
    hasPassword: true,
    ...usualAccount,
};

const daysAgo = (days: number, hour = 12) => {
    const date = new Date();
    date.setDate(date.getDate() - days);
    date.setHours(hour, 5, 0, 0);

    return date.toISOString();
};

let nextId = 1;

const entry = (kind: string, createdAt = daysAgo(0), changes = {}) => ({
    id: String(nextId++),
    kind,
    browser: "Chrome",
    system: "Windows",
    createdAt,
    ...changes,
});

const page = (items: unknown[], nextCursor: string | null = null) => ({
    status: 200,
    body: { items, nextCursor },
});

function openActivity({ hasPassword = true } = {}) {
    render(
        <LoginWatcher account={{ ...asha, hasPassword }}>
            <SecurityActivityScreen />
        </LoginWatcher>,
        { wrapper: QueryProvider },
    );

    return userEvent.setup();
}

const showOlder = () => screen.findByRole("button", { name: "Show older" });

test("shows what happened, grouped by day", async () => {
    fakeBackend(
        page([
            entry("PASSWORD_CHANGED", daysAgo(0, 18)),
            entry("LOGGED_IN_WITH_GOOGLE", daysAgo(0, 9), {
                browser: null,
                system: null,
            }),
            entry("LOGGED_OUT", daysAgo(1)),
        ]),
    );

    openActivity();
    expect(screen.getByText("Loading your activity…")).toBeVisible();

    const today = await screen.findByRole("region", { name: "Today" });
    const [changed, login] = within(today).getAllByRole("listitem");
    expect(changed).toHaveTextContent("Changed the password");
    expect(changed).toHaveTextContent("Chrome on Windows");
    expect(changed).toHaveTextContent("18:05");
    expect(login).toHaveTextContent("Logged in with Google");
    expect(login).toHaveTextContent("Unknown device");
    expect(login).toHaveTextContent("09:05");

    const yesterday = screen.getByRole("region", { name: "Yesterday" });
    expect(within(yesterday).getAllByRole("listitem")).toHaveLength(1);
    expect(screen.getByText(/^That is everything/)).toBeVisible();
    expect(
        screen.queryByRole("button", { name: "Show older" }),
    ).not.toBeInTheDocument();
});

test("says when our team did it", async () => {
    fakeBackend(
        page([
            entry("ACCOUNT_BLOCKED", daysAgo(0), {
                browser: null,
                system: null,
            }),
        ]),
    );
    openActivity();

    const row = await screen.findByRole("listitem");
    expect(row).toHaveTextContent("Our team blocked the account");
    expect(row).not.toHaveTextContent("Unknown device");
});

test("loads older entries, and one day stays one group", async () => {
    const requests = fakeBackend(
        page([entry("LOGGED_OUT")], "cursor-1"),
        page([entry("LOGGED_IN_WITH_PASSWORD")], "cursor-2"),
        page([entry("USERNAME_CHANGED", daysAgo(1))]),
    );
    const user = openActivity();

    await user.click(await showOlder());
    expect(await screen.findByText("Logged in")).toBeVisible();
    expect(screen.getAllByRole("region")).toHaveLength(1);
    expect(screen.getByText("2 entries are shown")).toBeInTheDocument();
    expect(await showOlder()).toHaveFocus();

    await user.click(await showOlder());
    expect(await screen.findByText("Changed the username")).toBeVisible();
    // The button is gone. Without a new place, a keyboard user would start at the top again.
    await waitFor(() =>
        expect(screen.getByText(/^That is everything/)).toHaveFocus(),
    );

    expect(requests.map(({ path }) => path)).toEqual([
        "/accounts/me/security-events",
        "/accounts/me/security-events?cursor=cursor-1",
        "/accounts/me/security-events?cursor=cursor-2",
    ]);
});

test("keeps the entries when the older ones do not load", async () => {
    const problem = {
        status: 429,
        body: { code: "TOO_MANY_REQUESTS", detail: "Too many tries." },
    };
    fakeBackend(
        page([entry("LOGGED_OUT")], "cursor-1"),
        problem,
        page([entry("LOGGED_IN_WITH_PASSWORD")]),
    );
    const user = openActivity();

    await user.click(await showOlder());

    expect(await screen.findByRole("alert")).toHaveTextContent(
        "We could not load the older entries",
    );
    expect(screen.getByText("Logged out")).toBeVisible();

    await user.click(screen.getByRole("button", { name: "Try again" }));

    expect(await screen.findByText("Logged in")).toBeVisible();
    expect(screen.queryByRole("alert")).not.toBeInTheDocument();
});

test("says when nothing could be loaded, and tries again", async () => {
    fakeBackend(
        {
            status: 429,
            body: { code: "TOO_MANY_REQUESTS", detail: "Too many tries." },
        },
        page([entry("LOGGED_OUT")]),
    );
    const user = openActivity();

    expect(await screen.findByRole("alert")).toHaveTextContent(
        "We could not load your activity",
    );
    await user.click(screen.getByRole("button", { name: "Try again" }));

    expect(await screen.findByText("Logged out")).toBeVisible();
});

test("an account from before the history has no entries", async () => {
    fakeBackend(page([]));

    openActivity();

    expect(await screen.findByText(/nothing here yet/)).toBeVisible();
});

test("says how to take the account back, as long as it works", async () => {
    fakeBackend(
        page([
            entry("EMAIL_CHANGED", daysAgo(6)),
            entry("EMAIL_CHANGED", daysAgo(8)),
        ]),
    );

    openActivity();

    const [isNew, isOld] = await screen.findAllByRole("listitem");
    expect(isNew).toHaveTextContent("take your account back");
    expect(isOld).not.toHaveTextContent("take your account back");
});

test("does not break with a kind that is newer than this page", async () => {
    fakeBackend(page([entry("SOMETHING_NEW")]));

    openActivity();

    expect(await screen.findByRole("listitem")).toHaveTextContent(
        "Changed something else",
    );
});

test("says what to do when it was someone else", () => {
    fakeBackend(page([]));

    openActivity();

    expect(
        screen.getByRole("link", { name: "Change your password" }),
    ).toHaveAttribute("href", "/settings#password");
    expect(screen.getByRole("link", { name: "your devices" })).toHaveAttribute(
        "href",
        "/settings#devices",
    );
});

test("a user without a password hears about Google", () => {
    fakeBackend(page([]));

    openActivity({ hasPassword: false });

    expect(screen.getByText(/open your Google account/)).toBeVisible();
    expect(
        screen.queryByRole("link", { name: "Change your password" }),
    ).not.toBeInTheDocument();
});
