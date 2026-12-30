import { useEffect } from "react";
import { act, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { Toaster } from "@/components/ui/toast";
import {
    LoginWatcher,
    useAccount,
} from "@/features/account/session/login-watcher";
import type { Area } from "@/lib/picture";
import { usualAccount } from "@/test/asha";
import { fakeBackend } from "@/test/fake-backend";
import { fakeUploads } from "@/test/fake-uploads";
import { cutOut, preparePicture } from "../photo/picture";
import type { Account } from "../session/login-state";
import { ProfileScreen } from "./profile-screen";

// Has its own tests, and its request would mix with the ones for the name.
vi.mock("../username/username-section", () => ({
    UsernameSection: () => null,
}));

// The same for this one.
vi.mock("@/features/public-profile/public-profile-section", () => ({
    PublicProfileSection: () => null,
}));

// jsdom cannot draw pictures.
vi.mock("../photo/picture");

vi.mock("../photo/crop-area", () => ({
    CropArea: ({ onChange }: { onChange: (area: Area) => void }) => {
        useEffect(() => onChange(AREA), [onChange]);

        return null;
    },
}));

const AREA = { x: 10, y: 0, width: 300, height: 300 };

const asha = {
    id: "1",
    name: "Asha",
    email: "asha@example.com",
    username: "asha",
    hasPassword: true,
    ...usualAccount,
};

/** Any other part of the app that shows the name, such as the menu. */
function Greeting() {
    return <p>Hello, {useAccount().name}</p>;
}

function openProfile(changes: Partial<Account> = {}) {
    render(
        <LoginWatcher account={{ ...asha, ...changes }}>
            <ProfileScreen />
            <Greeting />
            <Toaster />
        </LoginWatcher>,
        { wrapper: QueryProvider },
    );

    return { user: userEvent.setup(), name: screen.getByLabelText("Name") };
}

type User = ReturnType<typeof userEvent.setup>;

async function changeTo(user: User, input: HTMLElement, text: string) {
    await user.clear(input);
    await user.paste(text);
}

const save = (user: User) =>
    user.click(screen.getByRole("button", { name: "Save name" }));

/** Loads the account again, as the browser does when the user comes back to this tab. */
const comeBackToTheTab = () =>
    act(async () => void window.dispatchEvent(new Event("visibilitychange")));

test("shows the name and the email of the user", () => {
    const { name } = openProfile();

    expect(screen.getByRole("heading", { name: "Profile" })).toBeVisible();
    expect(name).toHaveValue("Asha");
    expect(screen.getByText("asha@example.com")).toBeVisible();
    expect(
        screen.getByRole("link", { name: "Change it in the settings" }),
    ).toHaveAttribute("href", "/settings");
});

test("saves a new name and shows it everywhere", async () => {
    const requests = fakeBackend({
        status: 200,
        body: { ...asha, name: "Asha Rao" },
    });
    const { user, name } = openProfile();

    await changeTo(user, name, "  Asha Rao ");
    await save(user);

    expect(await screen.findByText("Name saved")).toBeVisible();
    expect(requests).toEqual([
        { path: "/accounts/me", body: { name: "Asha Rao" } },
    ]);
    expect(screen.getByText("Hello, Asha Rao")).toBeVisible();
    expect(name).toHaveValue("Asha Rao");
});

test("the Enter key saves too", async () => {
    const requests = fakeBackend({
        status: 200,
        body: { ...asha, name: "Mira" },
    });
    const { user, name } = openProfile();

    await changeTo(user, name, "Mira");
    await user.keyboard("{Enter}");

    expect(await screen.findByText("Name saved")).toBeVisible();
    expect(requests).toHaveLength(1);
});

test.each([
    ["   ", "Enter your name."],
    ["a".repeat(101), "Use at most 100 characters."],
])("explains what is wrong with a name", async (text, message) => {
    const requests = fakeBackend();
    const { user, name } = openProfile();

    await changeTo(user, name, text);
    await save(user);

    expect(await screen.findByText(message)).toBeVisible();
    expect(name).toHaveAccessibleDescription(message);
    expect(name).toHaveFocus();
    expect(requests).toEqual([]);
});

test("keeps the text when the name could not be saved", async () => {
    fakeBackend("no connection");
    const { user, name } = openProfile();

    await changeTo(user, name, "Asha Rao");
    await save(user);

    expect(await screen.findByRole("alert")).toHaveTextContent(
        "Check your internet connection",
    );
    expect(name).toHaveValue("Asha Rao");
    expect(screen.getByText("Hello, Asha")).toBeVisible();
    expect(screen.queryByText("Name saved")).not.toBeInTheDocument();
});

test("says when the login has ended, and keeps the text", async () => {
    const ended = {
        status: 401,
        body: { code: "UNAUTHORIZED", detail: "Log in to continue." },
    };
    // The second answer is for the check of the login.
    fakeBackend(ended, ended);
    const { user, name } = openProfile();

    await changeTo(user, name, "Asha Rao");
    await save(user);

    expect(
        await screen.findByRole("dialog", { name: "Your login has ended" }),
    ).toBeVisible();
    expect(name).toHaveValue("Asha Rao");
});

test("shows a name that the user changed on another device", async () => {
    fakeBackend({ status: 200, body: { ...asha, name: "Mira" } });
    const { name } = openProfile();

    await comeBackToTheTab();

    await waitFor(() => expect(name).toHaveValue("Mira"));
});

test("a change on another device does not replace what the user types", async () => {
    fakeBackend({ status: 200, body: { ...asha, name: "Mira" } });
    const { user, name } = openProfile();

    await changeTo(user, name, "Asha R");
    await comeBackToTheTab();

    expect(await screen.findByText("Hello, Mira")).toBeVisible();
    expect(name).toHaveValue("Asha R");
});

/** Holds every answer back until the test gives it. */
function slowBackend() {
    const waiting: { method: string; answer: (name: string) => void }[] = [];

    document.cookie = "XSRF-TOKEN=token; path=/";
    vi.stubGlobal(
        "fetch",
        vi.fn(
            (_: string, options: RequestInit) =>
                new Promise<Response>((resolve, reject) => {
                    options.signal?.addEventListener("abort", () =>
                        reject(new DOMException("Cancelled", "AbortError")),
                    );

                    waiting.push({
                        method: options.method!,
                        answer: (name) =>
                            resolve(Response.json({ ...asha, name })),
                    });
                }),
        ),
    );

    return waiting;
}

test("what the user types while the name is being saved stays", async () => {
    const waiting = slowBackend();
    const { user, name } = openProfile();

    await changeTo(user, name, "Asha R");
    await save(user);
    await user.type(name, "ao");
    act(() => waiting[0].answer("Asha R"));

    expect(await screen.findByText("Hello, Asha R")).toBeVisible();
    expect(name).toHaveValue("Asha Rao");
});

test("an older answer does not bring back the old name", async () => {
    const waiting = slowBackend();
    const { user, name } = openProfile();

    await comeBackToTheTab();
    await changeTo(user, name, "Mira");
    await save(user);
    expect(waiting.map(({ method }) => method)).toEqual(["GET", "PATCH"]);

    act(() => waiting[1].answer("Mira"));
    expect(await screen.findByText("Hello, Mira")).toBeVisible();

    waiting[0].answer("Asha");
    // Nothing on the page shows that this answer has arrived, so wait a moment.
    await act(() => new Promise((resolve) => setTimeout(resolve, 100)));

    expect(screen.getByText("Hello, Mira")).toBeVisible();
    expect(name).toHaveValue("Mira");
});

test("the large tile shows the first letter while the user types", async () => {
    const { user, name } = openProfile();
    expect(screen.getByText("A")).toBeInTheDocument();

    await changeTo(user, name, "mira");

    expect(screen.getByText("M")).toBeInTheDocument();
});

/* ---- The photo ---- */

const PHOTO = "/api/v1/profile-photos/1";
const NEW_PHOTO = "/api/v1/profile-photos/2";
const picture = new File(["picture"], "goa.png", { type: "image/png" });
const square = new File(["square"], "photo.jpg", { type: "image/jpeg" });

const button = (name: string) => screen.getByRole("button", { name });
const adjustDialog = () =>
    screen.queryByRole("dialog", { name: "Adjust your photo" });
const shownPhoto = () => document.querySelector("img")?.getAttribute("src");

async function choose(user: User, file = picture) {
    vi.mocked(preparePicture).mockResolvedValue("blob:goa");
    vi.mocked(cutOut).mockResolvedValue(square);

    await user.upload(screen.getByLabelText("Your photo"), file);
}

test("adds a photo and shows it at once", async () => {
    const uploads = fakeUploads();
    const { user } = openProfile();

    await choose(user);
    expect(
        await screen.findByRole("dialog", { name: "Adjust your photo" }),
    ).toBeVisible();
    await user.click(button("Save photo"));

    await waitFor(() => expect(uploads).toHaveLength(1));
    expect(preparePicture).toHaveBeenCalledWith(picture);
    expect(cutOut).toHaveBeenCalledWith("blob:goa", AREA);
    expect(uploads[0]).toMatchObject({
        address: "POST /api/v1/accounts/me/photo",
        file: square,
    });
    expect(shownPhoto()).toBeUndefined();

    await uploads[0].answer(201, { url: PHOTO });

    expect(await screen.findByText("Photo saved")).toBeVisible();
    await waitFor(() => expect(adjustDialog()).not.toBeInTheDocument());
    expect(shownPhoto()).toBe(PHOTO);
    expect(button("Change photo")).toHaveFocus();
});

test("a photo that could not be saved stays in the dialog for a new try", async () => {
    const uploads = fakeUploads();
    const { user } = openProfile({ photoUrl: PHOTO });

    await choose(user);
    await user.click(await screen.findByRole("button", { name: "Save photo" }));
    await waitFor(() => expect(uploads).toHaveLength(1));
    await uploads[0].loseConnection();

    expect(await screen.findByRole("alert")).toHaveTextContent(
        "Check your internet connection",
    );

    await user.click(button("Save photo"));
    await waitFor(() => expect(uploads).toHaveLength(2));
    await uploads[1].answer(201, { url: NEW_PHOTO });

    expect(await screen.findByText("Photo saved")).toBeVisible();
    expect(shownPhoto()).toBe(NEW_PHOTO);
});

test("nothing is sent when the user cancels", async () => {
    const uploads = fakeUploads();
    const { user } = openProfile({ photoUrl: PHOTO });

    await choose(user);
    await user.click(await screen.findByRole("button", { name: "Cancel" }));

    await waitFor(() => expect(adjustDialog()).not.toBeInTheDocument());
    expect(uploads).toHaveLength(0);
    expect(shownPhoto()).toBe(PHOTO);
});

test("says why a picture cannot be opened, until the user takes another one", async () => {
    const { user } = openProfile();
    vi.mocked(preparePicture).mockRejectedValueOnce(
        new Error("This browser cannot open the picture."),
    );

    await user.upload(screen.getByLabelText("Your photo"), picture);
    expect(await screen.findByRole("alert")).toHaveTextContent(
        "This browser cannot open the picture.",
    );

    await choose(user);
    await screen.findByRole("dialog");
    expect(screen.queryByText(/cannot open/)).not.toBeInTheDocument();
});

test("takes the photo of the Google account", async () => {
    const photo = new Blob(["google"], { type: "image/jpeg" });
    const load = vi.fn(async () => new Response(photo));
    vi.stubGlobal("fetch", load);
    const { user } = openProfile({ hasGooglePhoto: true });
    vi.mocked(preparePicture).mockResolvedValue("blob:google");

    await user.click(button("Use my Google photo"));

    expect(await screen.findByRole("dialog")).toBeVisible();
    expect(load).toHaveBeenCalledWith("/api/v1/accounts/me/google-photo", {});
    expect(preparePicture).toHaveBeenCalledOnce();
});

test("says when Google does not answer", async () => {
    fakeBackend({
        status: 404,
        body: {
            code: "GOOGLE_PHOTO_NOT_FOUND",
            detail: "We could not get your photo from Google.",
        },
    });
    const { user } = openProfile({ hasGooglePhoto: true });

    await user.click(button("Use my Google photo"));

    expect(await screen.findByRole("alert")).toHaveTextContent(
        "We could not get your photo from Google.",
    );
    expect(adjustDialog()).not.toBeInTheDocument();
});

test("removes the photo after a question", async () => {
    const requests = fakeBackend({ status: 204 });
    const { user } = openProfile({ photoUrl: PHOTO });

    await user.click(button("Remove"));
    expect(requests).toEqual([]);
    await user.click(
        await screen.findByRole("button", { name: "Remove photo" }),
    );

    expect(await screen.findByText("Photo removed")).toBeVisible();
    expect(requests).toEqual([{ path: "/accounts/me/photo", body: null }]);
    expect(shownPhoto()).toBeUndefined();
    expect(screen.queryByRole("button", { name: "Remove" })).toBeNull();
    await waitFor(() => expect(button("Add a photo")).toHaveFocus());
});

test("only offers what is possible", () => {
    openProfile({ photosEnabled: false, hasGooglePhoto: true });

    expect(screen.queryByRole("button", { name: /photo/i })).toBeNull();
    expect(screen.queryByLabelText("Your photo")).not.toBeInTheDocument();
});
