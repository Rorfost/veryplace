import { act, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { Toaster } from "@/components/ui/toast";
import {
    LoginWatcher,
    useAccount,
} from "@/features/account/session/login-watcher";
import { openFreshPage } from "@/lib/fresh-page";
import { usualAccount } from "@/test/asha";
import { fakeBackend } from "@/test/fake-backend";
import { fakeUploads } from "@/test/fake-uploads";
import type { Account } from "../session/login-state";
import { UsernameGate } from "./username-gate";

vi.mock("@/lib/fresh-page");

const raj = {
    id: "1",
    name: "Raj Patel",
    email: "raj@example.com",
    username: null as string | null,
    hasPassword: true,
    ...usualAccount,
};

const nothingChosen = {
    username: null,
    suggestion: "rajpatel",
    oldUsername: null,
    nextChangeAt: null,
};

const suggests = (suggestion: string | null) => ({
    status: 200,
    body: { ...nothingChosen, suggestion },
});

const saves = (username: string) => ({
    status: 200,
    body: { ...nothingChosen, username, suggestion: null },
});

const isAvailable = (available: boolean) => ({
    status: 200,
    body: { available },
});

const NOT_AVAILABLE = "This username is not available. Choose another one.";
const RULE = "Use 3 to 30 letters, numbers or _, and start with a letter.";

beforeEach(() => void vi.mocked(openFreshPage).mockReset());

function Notes() {
    return (
        <main id="page" tabIndex={-1}>
            Notes of {useAccount().username}
            <p>Photo: {useAccount().photoUrl}</p>
            <Toaster />
        </main>
    );
}

function openPage(
    username: string | null = null,
    changes: Partial<Account> = {},
) {
    render(
        <LoginWatcher account={{ ...raj, username, ...changes }}>
            <UsernameGate>
                <Notes />
            </UsernameGate>
        </LoginWatcher>,
        { wrapper: QueryProvider },
    );

    return userEvent.setup();
}

type User = ReturnType<typeof openPage>;

const input = () => screen.getByLabelText("Username");

const save = (user: User) =>
    user.click(screen.getByRole("button", { name: "Use this username" }));

async function changeTo(user: User, text: string) {
    await user.clear(input());
    await user.paste(text);
}

/** Waits until the suggestion is there, so the answers of the backend stay in order. */
const suggestionIsThere = (suggestion = "rajpatel") =>
    waitFor(() => expect(input()).toHaveValue(suggestion));

test("a user with a username sees the page", () => {
    const requests = fakeBackend();

    openPage("raj");

    expect(screen.getByText("Notes of raj")).toBeVisible();
    expect(requests).toEqual([]);
});

test("a user without a username has to choose one first", () => {
    fakeBackend("no answer yet");

    openPage();

    expect(
        screen.getByRole("heading", { name: "Choose your username" }),
    ).toBeVisible();
    expect(screen.queryByText(/Notes of/)).not.toBeInTheDocument();
});

test("one click takes the suggestion and opens the page", async () => {
    const requests = fakeBackend(suggests("rajpatel"), saves("rajpatel"));
    const user = openPage();

    // The backend has just found it, so nobody has to check it again.
    expect(await screen.findByText("rajpatel is free")).toBeVisible();
    await save(user);

    expect(await screen.findByText("Notes of rajpatel")).toBeVisible();
    expect(requests).toEqual([
        { path: "/accounts/me/username", body: null },
        { path: "/accounts/me/username", body: { username: "rajpatel" } },
    ]);
});

test("the keyboard and the screen reader continue on the page", async () => {
    fakeBackend(suggests("rajpatel"), saves("rajpatel"));
    const user = openPage();

    await suggestionIsThere();
    await save(user);

    await waitFor(() => expect(screen.getByRole("main")).toHaveFocus());
    expect(screen.getByRole("main")).toHaveTextContent("Notes of rajpatel");
});

test("says that the username is public, and shows the future address", async () => {
    fakeBackend(suggests("rajpatel"));
    openPage();

    await suggestionIsThere();

    expect(screen.getByText(/Everyone can see your username/)).toBeVisible();
    expect(await screen.findByText("/u/rajpatel")).toBeVisible();
});

test("checks a name only after the user stops typing", async () => {
    const requests = fakeBackend(suggests("rajpatel"), isAvailable(true));
    const user = openPage();
    await suggestionIsThere();

    await user.clear(input());
    await user.type(input(), "mira_7");

    expect(screen.getByText("Checking…")).toBeVisible();
    expect(await screen.findByText("mira_7 is free")).toBeVisible();
    expect(requests.map(({ path }) => path)).toEqual([
        "/accounts/me/username",
        "/username-availability?username=mira_7",
    ]);
});

test("says when a name is not free, and does not send it", async () => {
    const requests = fakeBackend(suggests("rajpatel"), isAvailable(false));
    const user = openPage();
    await suggestionIsThere();

    await changeTo(user, "admin");
    expect(await screen.findByText(NOT_AVAILABLE)).toBeVisible();
    expect(input()).toBeInvalid();

    await save(user);

    expect(await screen.findByRole("alert")).toHaveTextContent(NOT_AVAILABLE);
    expect(input()).toHaveFocus();
    expect(input()).toHaveValue("admin");
    expect(requests).toHaveLength(2);
});

test("a check that fails does not stop the user", async () => {
    fakeBackend(
        suggests("rajpatel"),
        {
            status: 429,
            body: { code: "TOO_MANY_REQUESTS", detail: "Too many tries." },
        },
        saves("mira"),
    );
    const user = openPage();
    await suggestionIsThere();

    await changeTo(user, "mira");
    expect(
        await screen.findByText(
            "We could not check this username. You can still try it.",
        ),
    ).toBeVisible();
    await save(user);

    expect(await screen.findByText("Notes of mira")).toBeVisible();
});

test.each(["", "ra", "7raj", "raj patel", "raj.patel", "a".repeat(31)])(
    "explains the rule for %j and sends nothing",
    async (text) => {
        const requests = fakeBackend(suggests("rajpatel"));
        const user = openPage();
        await suggestionIsThere();

        await user.clear(input());
        if (text) {
            await user.paste(text);
        }

        // Only help at first. The user may still be typing.
        expect(screen.getByText(RULE)).toBeVisible();
        expect(input()).toBeValid();

        await save(user);

        expect(await screen.findByRole("alert")).toHaveTextContent(RULE);
        expect(input()).toHaveFocus();
        expect(input()).toHaveAccessibleDescription(
            expect.stringContaining(RULE),
        );
        expect(requests).toHaveLength(1);
    },
);

test("capital letters become small ones", async () => {
    const requests = fakeBackend(
        suggests("rajpatel"),
        isAvailable(true),
        saves("mira"),
    );
    const user = openPage();
    await suggestionIsThere();

    await changeTo(user, " Mira ");
    expect(await screen.findByText("mira is free")).toBeVisible();
    expect(screen.getByText("/u/mira")).toBeVisible();

    await save(user);

    expect(await screen.findByText("Notes of mira")).toBeVisible();
    expect(requests.at(-1)?.body).toEqual({ username: "mira" });
});

test("when someone else was faster, the text stays and the name counts as taken", async () => {
    const requests = fakeBackend(suggests("rajpatel"), isAvailable(true), {
        status: 409,
        body: { code: "USERNAME_TAKEN", detail: NOT_AVAILABLE },
    });
    const user = openPage();
    await suggestionIsThere();

    await changeTo(user, "mira");
    await screen.findByText("mira is free");
    await save(user);

    expect(await screen.findByRole("alert")).toHaveTextContent(NOT_AVAILABLE);
    expect(input()).toHaveValue("mira");
    expect(input()).toHaveFocus();

    // The same name again does not say "free" because of the old check.
    await user.type(input(), "{Backspace}a");

    expect(await screen.findByText(NOT_AVAILABLE)).toBeVisible();
    expect(screen.queryByText("mira is free")).not.toBeInTheDocument();
    expect(requests).toHaveLength(3);
});

test("the suggestion can be taken too, and then it does not count as free", async () => {
    const requests = fakeBackend(suggests("rajpatel"), {
        status: 409,
        body: { code: "USERNAME_TAKEN", detail: NOT_AVAILABLE },
    });
    const user = openPage();
    await suggestionIsThere();

    await save(user);
    expect(await screen.findByRole("alert")).toHaveTextContent(NOT_AVAILABLE);

    await user.type(input(), "{Backspace}l");

    expect(screen.getByText(NOT_AVAILABLE)).toBeVisible();
    expect(screen.queryByText("rajpatel is free")).not.toBeInTheDocument();
    expect(requests).toHaveLength(2);
});

test("the suggestion does not replace what the user has typed", async () => {
    let answer: (response: Response) => void = () => {};
    vi.stubGlobal(
        "fetch",
        vi.fn(() => new Promise<Response>((resolve) => (answer = resolve))),
    );
    const user = openPage();

    await user.type(input(), "mi");
    answer(Response.json(nothingChosen));
    await act(() => new Promise((resolve) => setTimeout(resolve, 50)));

    expect(input()).toHaveValue("mi");
});

test("without a suggestion, the user writes a name", async () => {
    fakeBackend(suggests(null), isAvailable(true));
    const user = openPage();

    expect(input()).toHaveValue("");
    await user.click(input());
    await user.paste("mira");

    expect(await screen.findByText("mira is free")).toBeVisible();
});

test("a lost connection keeps the text and says what to do", async () => {
    fakeBackend(suggests("rajpatel"), "no connection");
    const user = openPage();
    await suggestionIsThere();

    await save(user);

    expect(await screen.findByRole("alert")).toHaveTextContent(
        "Check your internet connection",
    );
    expect(input()).toHaveValue("rajpatel");
});

test("a username from another tab opens the page here too", async () => {
    fakeBackend(
        suggests("rajpatel"),
        // The page then loads the account and the username again.
        { status: 200, body: { ...raj, username: "raj" } },
        saves("raj"),
    );
    openPage();
    await suggestionIsThere();

    act(() => {
        document.dispatchEvent(
            new Event("visibilitychange", { bubbles: true }),
        );
    });

    expect(await screen.findByText("Notes of raj")).toBeVisible();
});

test("the user can log out in place of choosing", async () => {
    const requests = fakeBackend(suggests("rajpatel"), { status: 204 });
    const user = openPage();
    await suggestionIsThere();

    expect(screen.getByText("raj@example.com")).toBeVisible();
    await user.click(screen.getByRole("button", { name: "Log out" }));

    await waitFor(() => expect(openFreshPage).toHaveBeenCalledWith("/login"));
    expect(requests.at(-1)?.path).toBe("/auth/logout");
});

test("the first letters fall into their places while the user types", async () => {
    fakeBackend(suggests(null));
    const user = openPage();

    await user.type(input(), "Q-z");

    expect(screen.getByText("q")).toBeInTheDocument();
    expect(screen.getByText("z")).toBeInTheDocument();
    expect(screen.queryByText("-")).not.toBeInTheDocument();
});

/* ---- The Google photo ---- */

/** Answers by address, because the photo and the suggestion load at the same time. */
function backendWithGooglePhoto(photo: () => Response) {
    vi.stubGlobal(
        "URL",
        Object.assign(URL, { createObjectURL: () => "blob:me" }),
    );
    vi.stubGlobal(
        "fetch",
        vi.fn(async (address: string, { method }: RequestInit) => {
            if (address.endsWith("/google-photo")) {
                return photo();
            }

            return Response.json(
                method === "PATCH"
                    ? saves("rajpatel").body
                    : suggests("rajpatel").body,
            );
        }),
    );
}

const googlePhoto = () =>
    new Response("me", { headers: { "Content-Type": "image/jpeg" } });

const photoChoice = () =>
    screen.queryByRole("checkbox", { name: "Use my Google photo" });

test("takes the Google photo too, after the username is saved", async () => {
    backendWithGooglePhoto(googlePhoto);
    const uploads = fakeUploads();
    const user = openPage(null, { hasGooglePhoto: true });

    expect(photoChoice()).toBeChecked();
    await waitFor(() =>
        expect(document.querySelector("img")).toHaveAttribute("src", "blob:me"),
    );
    await suggestionIsThere();
    expect(uploads).toHaveLength(0);
    await save(user);

    expect(await screen.findByText("Notes of rajpatel")).toBeVisible();
    await waitFor(() => expect(uploads).toHaveLength(1));
    expect(uploads[0].address).toBe("POST /api/v1/accounts/me/photo");
    expect(uploads[0].file.type).toBe("image/jpeg");
    await uploads[0].answer(201, { url: "/photo/1" });

    expect(await screen.findByText("Photo: /photo/1")).toBeVisible();
});

test("does not take the Google photo when the user says no", async () => {
    backendWithGooglePhoto(googlePhoto);
    const uploads = fakeUploads();
    const user = openPage(null, { hasGooglePhoto: true });
    await suggestionIsThere();

    await user.click(photoChoice()!);
    expect(document.querySelector("img")).toBeNull();
    await save(user);

    expect(await screen.findByText("Notes of rajpatel")).toBeVisible();
    await act(() => new Promise((resolve) => setTimeout(resolve, 50)));
    expect(uploads).toHaveLength(0);
});

test("a photo that cannot be saved does not stop the user", async () => {
    backendWithGooglePhoto(googlePhoto);
    const uploads = fakeUploads();
    const user = openPage(null, { hasGooglePhoto: true });
    await suggestionIsThere();

    await save(user);
    await waitFor(() => expect(uploads).toHaveLength(1));
    await uploads[0].loseConnection();

    expect(screen.getByText("Notes of rajpatel")).toBeVisible();
    expect(
        await screen.findByText("We could not save your photo"),
    ).toBeVisible();
});

test("does not offer a photo that Google does not give", async () => {
    backendWithGooglePhoto(() =>
        Response.json(
            { code: "GOOGLE_PHOTO_NOT_FOUND", detail: "No photo" },
            { status: 404 },
        ),
    );
    openPage(null, { hasGooglePhoto: true });

    await waitFor(() => expect(photoChoice()).not.toBeInTheDocument());
});
