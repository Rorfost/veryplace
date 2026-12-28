import { act, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { Toaster } from "@/components/ui/toast";
import {
    LoginWatcher,
    useAccount,
} from "@/features/account/session/login-watcher";
import { usualAccount } from "@/test/asha";
import { fakeBackend } from "@/test/fake-backend";
import { UsernameSection } from "./username-section";

const asha = {
    id: "1",
    name: "Asha",
    email: "asha@example.com",
    username: "asha",
    hasPassword: true,
    ...usualAccount,
};

const canChange = {
    username: "asha",
    suggestion: null,
    oldUsername: null,
    nextChangeAt: null,
};

/** The user was "mira" before. */
const changedRecently = {
    ...canChange,
    oldUsername: "mira",
    nextChangeAt: "2027-01-23T12:00:00Z",
};

const ok = (body: unknown) => ({ status: 200, body });

function Menu() {
    return <p>Menu of {useAccount().username}</p>;
}

function openProfile() {
    render(
        <LoginWatcher account={asha}>
            <UsernameSection />
            <Menu />
            <Toaster />
        </LoginWatcher>,
        { wrapper: QueryProvider },
    );

    return userEvent.setup();
}

type User = ReturnType<typeof openProfile>;

const input = () => screen.getByLabelText("Username");

const save = (user: User) =>
    user.click(screen.getByRole("button", { name: "Save username" }));

async function changeTo(user: User, text: string) {
    await user.clear(input());
    await user.paste(text);
}

test("shows the username at once, and does not check it", async () => {
    const requests = fakeBackend(ok(canChange));

    openProfile();

    expect(input()).toHaveValue("asha");
    expect(screen.getByText("/u/asha")).toBeVisible();

    // Longer than the wait before a check.
    await act(() => new Promise((resolve) => setTimeout(resolve, 600)));

    expect(screen.queryByText("asha is free")).not.toBeInTheDocument();
    expect(requests.map(({ path }) => path)).toEqual(["/accounts/me/username"]);
});

test("says before a change that the old username stays with the user", async () => {
    fakeBackend(ok(canChange), ok({ available: true }));
    const user = openProfile();
    expect(screen.queryByText(/belongs to you/)).not.toBeInTheDocument();

    await changeTo(user, "mira");

    expect(
        screen.getByText(/still belongs to you, and nobody else can take it/),
    ).toBeVisible();
    expect(await screen.findByText("mira is free")).toBeVisible();
});

test("the own username with capital letters is not a change", async () => {
    fakeBackend(ok(canChange));
    const user = openProfile();

    await changeTo(user, "ASHA");

    expect(screen.queryByText(/belongs to you/)).not.toBeInTheDocument();
    expect(screen.queryByText("asha is free")).not.toBeInTheDocument();
});

test("a new username shows everywhere, with the date of the next change", async () => {
    const requests = fakeBackend(
        ok(canChange),
        ok({ available: true }),
        ok({
            username: "mira",
            suggestion: null,
            oldUsername: "asha",
            nextChangeAt: "2027-01-23T12:00:00Z",
        }),
    );
    const user = openProfile();

    await changeTo(user, "Mira");
    await screen.findByText("mira is free");
    await save(user);

    expect(await screen.findByText("Username saved")).toBeVisible();
    expect(screen.getByText("Menu of mira")).toBeVisible();
    expect(input()).toHaveValue("mira");
    expect(input()).toHaveAttribute("readonly");
    expect(screen.getByText(/after 23 January 2027/)).toBeVisible();
    expect(requests.at(-1)).toEqual({
        path: "/accounts/me/username",
        body: { username: "mira" },
    });

    // The button is gone, so the focus must not get lost.
    expect(input()).toHaveFocus();
});

test("after a change, the user can only take the old username back", async () => {
    const requests = fakeBackend(
        ok(changedRecently),
        ok({
            ...changedRecently,
            username: "mira",
            oldUsername: "asha",
        }),
    );
    const user = openProfile();

    expect(await screen.findByText(/after 23 January 2027/)).toBeVisible();
    expect(input()).toHaveAttribute("readonly");
    expect(
        screen.queryByRole("button", { name: "Save username" }),
    ).not.toBeInTheDocument();

    await user.click(
        screen.getByRole("button", { name: "Take old username back" }),
    );

    const dialog = await screen.findByRole("alertdialog", {
        name: "Take your old username back?",
    });
    expect(dialog).toHaveTextContent("Your username will be mira again");
    expect(dialog).toHaveTextContent("asha still belongs to you too");
    expect(requests).toHaveLength(1);

    await user.click(screen.getByRole("button", { name: "Take it back" }));

    expect(await screen.findByText("Menu of mira")).toBeVisible();
    await waitFor(() => expect(input()).toHaveValue("mira"));
    expect(requests.at(-1)?.body).toEqual({ username: "mira" });
});

test("the user can keep the new username", async () => {
    const requests = fakeBackend(ok(changedRecently));
    const user = openProfile();

    await user.click(
        await screen.findByRole("button", { name: "Take old username back" }),
    );
    await user.click(await screen.findByRole("button", { name: "Cancel" }));

    await waitFor(() =>
        expect(screen.queryByRole("alertdialog")).not.toBeInTheDocument(),
    );
    expect(requests).toHaveLength(1);
    expect(screen.getByText("Menu of asha")).toBeVisible();
});

test("a change on another device shows the date in place of the form", async () => {
    fakeBackend(
        ok(canChange),
        ok({ available: true }),
        {
            status: 409,
            body: {
                code: "USERNAME_CHANGED_RECENTLY",
                detail: "You can choose a new username only once every 30 days.",
            },
        },
        // The page then loads the account and the username again.
        ok({ ...asha, username: "asha2" }),
        ok({ ...changedRecently, username: "asha2", oldUsername: "asha" }),
    );
    const user = openProfile();

    await changeTo(user, "mira");
    await screen.findByText("mira is free");
    await save(user);

    expect(await screen.findByText(/after 23 January 2027/)).toBeVisible();
    await waitFor(() => expect(input()).toHaveValue("asha2"));
});

test("keeps the text when the username could not be saved", async () => {
    fakeBackend(ok(canChange), ok({ available: true }), "no connection");
    const user = openProfile();

    await changeTo(user, "mira");
    await screen.findByText("mira is free");
    await save(user);

    expect(await screen.findByRole("alert")).toHaveTextContent(
        "Check your internet connection",
    );
    expect(input()).toHaveValue("mira");
    expect(screen.getByText("Menu of asha")).toBeVisible();
});
