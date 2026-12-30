import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { Toaster } from "@/components/ui/toast";
import { LoginWatcher } from "@/features/account/session/login-watcher";
import { asha as me } from "@/test/asha";
import { fakeBackend } from "@/test/fake-backend";
import { someUser } from "@/test/some-user";
import type { UserDetails } from "./queries";
import { UserScreen } from "./user-screen";

const replace = vi.fn();

vi.mock("next/navigation", () => ({ useRouter: () => ({ replace }) }));

const now = new Date().toISOString();

const someDetails: UserDetails = {
    account: {
        user: someUser,
        oldUsernames: ["asha_old"],
        isEmailConfirmed: true,
        hasPassword: true,
        hasGoogleLogin: true,
        hasPhoto: false,
        lastLoginAt: now,
        deletedAt: null,
        restorableUntil: null,
        blockedAt: null,
        blockReason: null,
    },
    profile: { isPublic: false, photoUrl: null, blockReason: null },
    devices: [
        {
            id: "device-1",
            browser: "Chrome",
            system: "Windows",
            lastUsedAt: now,
        },
        {
            id: "device-2",
            browser: "Safari",
            system: "iPhone",
            lastUsedAt: now,
        },
    ],
    sharing: {
        kinds: [
            {
                kind: "LINK",
                items: 12,
                newItems: 3,
                blockedItems: 1,
                opens: 90,
            },
        ],
        newOpens: 7,
    },
    files: {
        files: 4,
        filesInTheTrash: 2,
        usedBytes: 3 * 1024 * 1024,
        trafficBytes: 1024 * 1024 * 1024,
        maxBytes: 500 * 1024 * 1024,
        hasOwnLimit: false,
    },
    notes: { notes: 21, notesInTheTrash: 5 },
    tasks: { tasks: 34, tasksInTheTrash: 7 },
    bookmarks: { bookmarks: 58, bookmarksInTheTrash: 9 },
    possibleActions: [
        "LOG_OUT_DEVICE",
        "LOG_OUT_EVERYWHERE",
        "SEND_PASSWORD_RESET",
        "REMOVE_USERNAME",
        "BLOCK",
        "DELETE",
    ],
};

const blocked: UserDetails = {
    ...someDetails,
    account: {
        ...someDetails.account,
        user: { ...someUser, status: "BLOCKED" },
        blockedAt: now,
        blockReason: "PHISHING",
    },
    devices: [],
    possibleActions: ["REMOVE_USERNAME", "UNBLOCK", "DELETE"],
};

const answer = (body: unknown, status = 200) => ({ status, body });

const list = (...items: unknown[]) => answer({ items, nextCursor: null });

/** The page itself, and its three lists. */
const page = (details: UserDetails = someDetails) => [
    answer(details),
    list(),
    list(),
    list(),
];

/** The lists that load again after an action. */
const listsAgain = [list(), list()];

async function openUser() {
    render(
        <LoginWatcher account={me}>
            <UserScreen userId="user-1" />
            <Toaster />
        </LoginWatcher>,
        { wrapper: QueryProvider },
    );
    await screen.findByRole("heading", { level: 1 });
    await screen.findByText("Our team did not change anything here.");

    return userEvent.setup();
}

/** The value next to a name, such as "Active" for "Status". */
const fact = (name: string) =>
    screen.getByText(name, { selector: "dt" }).nextElementSibling;

const button = (name: string | RegExp) => screen.getByRole("button", { name });

const dialog = () => within(screen.getByRole("dialog"));

test("shows the account and the numbers of a user", async () => {
    const requests = fakeBackend(...page());
    await openUser();

    expect(screen.getByRole("heading", { name: "asha" })).toBeVisible();
    expect(fact("Status")).toHaveTextContent("Active");
    expect(fact("Name")).toHaveTextContent("Asha Rao");
    expect(fact("Old usernames")).toHaveTextContent("asha_old");
    expect(fact("Email")).toHaveTextContent("asha@example.com");
    expect(fact("Logs in with")).toHaveTextContent("Password or Google");
    expect(fact("Account ID")).toHaveTextContent("user-1");
    expect(
        screen.queryByText("Blocked", { selector: "dt" }),
    ).not.toBeInTheDocument();

    expect(screen.getByText("3 MB")).toBeVisible();
    expect(screen.getByText("1 GB")).toBeVisible();
    expect(screen.getByText("2 in the trash")).toBeVisible();
    expect(screen.getByText("21")).toBeVisible();
    expect(screen.getByText("5 in the trash")).toBeVisible();
    expect(screen.getByText("34")).toBeVisible();
    expect(screen.getByText("58")).toBeVisible();
    expect(screen.getByText("7 in the trash")).toBeVisible();
    expect(screen.getByRole("row", { name: "Links 12 3 1 90" })).toBeVisible();

    expect(requests.map(({ path }) => path)).toEqual([
        "/admin/users/user-1",
        "/admin/users/user-1/report-cases",
        "/admin/users/user-1/security-events",
        "/admin/actions?group=CHANGES&userId=user-1",
    ]);
});

test("shows why and since when a user is blocked", async () => {
    fakeBackend(...page(blocked));
    await openUser();

    expect(fact("Status")).toHaveTextContent("Blocked");
    expect(fact("Blocked")).toHaveTextContent(/^today at .+ Reason: Phishing$/);
    expect(
        screen.getByText("This user is not logged in anywhere."),
    ).toBeVisible();
    expect(
        screen.queryByRole("button", { name: "Block" }),
    ).not.toBeInTheDocument();
});

test("a block needs a reason and the password", async () => {
    const requests = fakeBackend(
        ...page(),
        answer(
            {
                code: "WRONG_CURRENT_PASSWORD",
                detail: "The current password is not correct.",
            },
            400,
        ),
        answer(blocked, 201),
        ...listsAgain,
    );
    const user = await openUser();

    await user.click(button("Block"));
    await user.click(dialog().getByRole("button", { name: "Block" }));
    expect(dialog().getByText("Choose a reason.")).toBeVisible();
    expect(dialog().getByText("Enter your password.")).toBeVisible();

    await user.click(dialog().getByRole("radio", { name: "Phishing" }));
    await user.type(dialog().getByLabelText("Note (optional)"), " A bank ");
    await user.type(dialog().getByLabelText("Current password"), "wrong");
    await user.click(dialog().getByRole("button", { name: "Block" }));
    expect(
        await dialog().findByText("The current password is not correct."),
    ).toBeVisible();

    await user.click(dialog().getByRole("button", { name: "Block" }));
    expect(await screen.findByText("The user is blocked")).toBeVisible();
    expect(fact("Status")).toHaveTextContent("Blocked");
    // The button is gone, so a keyboard user would start at the top again.
    expect(screen.getByRole("heading", { name: "Actions" })).toHaveFocus();

    expect(requests[5]).toEqual({
        path: "/admin/users/user-1/actions",
        body: {
            action: "BLOCK",
            reason: "PHISHING",
            note: "A bank",
            currentPassword: "wrong",
        },
    });
});

test("without a clear reason, a block needs a note", async () => {
    fakeBackend(...page());
    const user = await openUser();

    await user.click(button("Block"));
    await user.click(dialog().getByRole("radio", { name: "Something else" }));
    await user.type(dialog().getByLabelText("Current password"), "secret");
    await user.click(dialog().getByRole("button", { name: "Block" }));

    expect(dialog().getByText(/^Write a few words/)).toBeVisible();
});

test("a deletion needs a note", async () => {
    fakeBackend(...page());
    const user = await openUser();

    await user.click(button("Delete the account"));
    expect(
        dialog().getByText(/can restore the account for 30 days/),
    ).toBeVisible();
    await user.type(dialog().getByLabelText("Current password"), "secret");
    await user.click(
        dialog().getByRole("button", { name: "Delete the account" }),
    );

    expect(dialog().getByText(/^Write a few words/)).toBeVisible();
});

test("a deleted account can go for good, and the page goes back to the list", async () => {
    const requests = fakeBackend(
        ...page({
            ...someDetails,
            account: {
                ...someDetails.account,
                user: { ...someUser, status: "DELETED" },
                deletedAt: now,
                restorableUntil: now,
            },
            devices: [],
            possibleActions: ["RESTORE", "DELETE_FOR_GOOD"],
        }),
        { status: 204 },
        list(),
    );
    const user = await openUser();

    await user.click(button("Delete for good now"));
    expect(dialog().getByText(/^Everything in it is gone/)).toBeVisible();
    await user.type(dialog().getByLabelText("Current password"), "secret");
    await user.click(
        dialog().getByRole("button", { name: "Delete for good now" }),
    );
    expect(dialog().getByText(/^Write a few words/)).toBeVisible();

    await user.type(dialog().getByLabelText("Why?"), "Asked by email");
    await user.click(
        dialog().getByRole("button", { name: "Delete for good now" }),
    );

    expect(
        await screen.findByText("The account is gone for good"),
    ).toBeVisible();
    expect(replace).toHaveBeenCalledExactlyOnceWith("/admin/users");
    expect(requests[4]).toEqual({
        path: "/admin/users/user-1/actions",
        body: {
            action: "DELETE_FOR_GOOD",
            note: "Asked by email",
            currentPassword: "secret",
        },
    });
});

test("the dialog forgets the password when it closes", async () => {
    fakeBackend(...page());
    const user = await openUser();

    await user.click(button("Block"));
    await user.type(dialog().getByLabelText("Current password"), "secret");
    await user.click(dialog().getByRole("button", { name: "Cancel" }));
    await user.click(button("Block"));

    expect(dialog().getByLabelText("Current password")).toHaveValue("");
});

test("most actions need only a click", async () => {
    const requests = fakeBackend(
        ...page(),
        answer(someDetails, 201),
        ...listsAgain,
    );
    const user = await openUser();

    await user.click(button("Send a password link"));
    expect(
        dialog().queryByLabelText("Current password"),
    ).not.toBeInTheDocument();
    await user.click(
        dialog().getByRole("button", { name: "Send a password link" }),
    );

    expect(await screen.findByText("The link is on its way")).toBeVisible();
    expect(requests[4].body).toEqual({ action: "SEND_PASSWORD_RESET" });
});

test("logs out one device", async () => {
    const requests = fakeBackend(
        ...page(),
        answer({ ...someDetails, devices: [someDetails.devices[0]] }, 201),
        ...listsAgain,
    );
    const user = await openUser();

    await user.click(button(/^Log out Safari on iPhone/));
    await user.click(dialog().getByRole("button", { name: "Log out" }));

    expect(await screen.findByText("The device is logged out")).toBeVisible();
    expect(screen.queryByText("Safari on iPhone")).not.toBeInTheDocument();
    expect(requests[4].body).toEqual({
        action: "LOG_OUT_DEVICE",
        deviceId: "device-2",
    });
});

test("takes away the username that the admin chose", async () => {
    const requests = fakeBackend(
        ...page(),
        answer(someDetails, 201),
        ...listsAgain,
    );
    const user = await openUser();

    await user.click(button("Take away a username"));
    expect(dialog().getByRole("radio", { name: "asha" })).toBeChecked();
    await user.click(dialog().getByRole("radio", { name: "asha_old" }));
    await user.click(
        dialog().getByRole("button", { name: "Take away a username" }),
    );

    expect(await screen.findByText("The username is gone")).toBeVisible();
    expect(requests[4].body).toEqual({
        action: "REMOVE_USERNAME",
        username: "asha_old",
    });
});

test("the admin sees the photo of a public profile, and can stop it", async () => {
    const publicUser: UserDetails = {
        ...someDetails,
        profile: {
            isPublic: true,
            photoUrl: "/api/v1/admin/users/user-1/photos/photo-1",
            blockReason: null,
        },
        possibleActions: ["STOP_PROFILE"],
    };
    const requests = fakeBackend(
        ...page(publicUser),
        answer(
            {
                ...publicUser,
                profile: {
                    isPublic: false,
                    photoUrl: null,
                    blockReason: "SPAM",
                },
                possibleActions: ["ALLOW_PROFILE"],
            },
            201,
        ),
        ...listsAgain,
    );
    const user = await openUser();

    expect(fact("Profile")).toHaveTextContent(/^Public/);
    expect(document.querySelector("img")).toHaveAttribute(
        "src",
        "/api/v1/admin/users/user-1/photos/photo-1",
    );

    await user.click(button("Stop the public profile"));
    await user.click(dialog().getByRole("radio", { name: /Spam/ }));
    await user.click(
        dialog().getByRole("button", { name: "Stop the public profile" }),
    );

    await screen.findByRole("button", { name: "Allow the public profile" });
    expect(fact("Profile")).toHaveTextContent(/You stopped it/);
    expect(document.querySelector("img")).toBeNull();
    expect(requests[4].body).toEqual({
        action: "STOP_PROFILE",
        reason: "SPAM",
    });
});

test("a private profile has no photo for the admin", async () => {
    fakeBackend(
        ...page({
            ...someDetails,
            account: { ...someDetails.account, hasPhoto: true },
        }),
    );
    await openUser();

    expect(fact("Profile")).toHaveTextContent(/^Private/);
    expect(document.querySelector("img")).toBeNull();
});

test("the admin gives a user more space", async () => {
    const requests = fakeBackend(
        ...page({
            ...someDetails,
            possibleActions: ["CHANGE_STORAGE_LIMIT"],
        }),
        answer(someDetails, 201),
        ...listsAgain,
    );
    const user = await openUser();

    await user.click(button("Change the space"));
    await user.click(dialog().getByRole("radio", { name: "2 GB" }));
    await user.click(
        dialog().getByRole("button", { name: "Change the space" }),
    );

    await screen.findByText("The space is changed");
    expect(requests[4].body).toEqual({
        action: "CHANGE_STORAGE_LIMIT",
        storageLimitBytes: 2 * 1024 ** 3,
    });
});

test("an old page shows how the account is now", async () => {
    fakeBackend(
        ...page(),
        answer({ code: "USER_CHANGED", detail: "Something changed." }, 409),
        ...page(blocked),
    );
    const user = await openUser();

    await user.click(button("Send a password link"));
    await user.click(
        dialog().getByRole("button", { name: "Send a password link" }),
    );

    expect((await screen.findAllByText("Something changed."))[0]).toBeVisible();
    await vi.waitFor(() => expect(fact("Status")).toHaveTextContent("Blocked"));
});

test("the admin cannot change the own account here", async () => {
    fakeBackend(
        ...page({
            ...someDetails,
            account: {
                ...someDetails.account,
                user: { ...someUser, id: me.id },
            },
            possibleActions: [],
        }),
    );
    await openUser();

    expect(screen.getByText(/^This is your own account/)).toBeVisible();
    expect(
        screen.queryByRole("button", { name: /^Log out/ }),
    ).not.toBeInTheDocument();
});

test("shows reports, logins and what the team did", async () => {
    fakeBackend(
        answer(someDetails),
        list({
            id: "case-1",
            status: "NEW",
            kind: "LINK",
            link: "/s/asha/trip",
            reasons: [{ reason: "SPAM", reports: 2 }],
            lastReportAt: now,
        }),
        list(
            {
                id: "event-1",
                kind: "DEVICE_LOGGED_OUT_BY_US",
                browser: null,
                system: null,
                createdAt: now,
            },
            {
                id: "event-2",
                kind: "LOGGED_IN_WITH_PASSWORD",
                browser: "Chrome",
                system: "Windows",
                createdAt: now,
            },
        ),
        list({
            id: "action-1",
            kind: "DEVICE_LOGGED_OUT",
            admin: { ...someUser, id: "admin", username: "raj" },
            user: someUser,
            reason: null,
            note: "Lost phone",
            username: null,
            reportCaseId: null,
            createdAt: now,
        }),
    );
    render(
        <LoginWatcher account={me}>
            <UserScreen userId="user-1" />
        </LoginWatcher>,
        { wrapper: QueryProvider },
    );

    expect(
        await screen.findByRole("link", { name: "/s/asha/trip" }),
    ).toHaveAttribute("href", "/admin/reports/case-1");
    expect(
        await screen.findByText("Our team logged out one device"),
    ).toBeVisible();
    expect(screen.getByText(/^Chrome on Windows, today at/)).toBeVisible();
    expect(
        await screen.findByText("Logged out one device of this user"),
    ).toBeVisible();
    expect(screen.getByText("Lost phone")).toBeVisible();
    expect(screen.getByText(/^raj, today at/)).toBeVisible();
});

test("an address that does not exist leads back to the list", async () => {
    fakeBackend(answer({ code: "USER_NOT_FOUND", detail: "Gone." }, 404));
    render(<UserScreen userId="user-1" />, { wrapper: QueryProvider });

    expect(await screen.findByText("This user is not here")).toBeVisible();
    expect(
        screen.getByRole("link", { name: "Back to the list" }),
    ).toHaveAttribute("href", "/admin/users");
});
