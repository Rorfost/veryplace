import { act, render, screen, waitFor } from "@testing-library/react";
import { useMutation, useQuery } from "@tanstack/react-query";
import userEvent from "@testing-library/user-event";
import { beforeEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { api } from "@/lib/api-client";
import { openFreshPage, reloadPage } from "@/lib/fresh-page";
import { usualAccount } from "@/test/asha";
import { fakeBackend } from "@/test/fake-backend";
import { openAnotherTab } from "@/test/open-another-tab";
import { LoginWatcher, useAccount } from "./login-watcher";

vi.mock("@/lib/fresh-page");

const asha = {
    id: "1",
    name: "Asha",
    email: "asha@example.com",
    username: "asha",
    hasPassword: true,
    ...usualAccount,
};
const ravi = {
    id: "2",
    name: "Ravi",
    email: "ravi@example.com",
    username: "ravi",
    hasPassword: true,
    ...usualAccount,
};

const loginNeeded = {
    status: 401,
    body: { code: "UNAUTHORIZED", detail: "Log in to continue." },
};

beforeEach(() => {
    vi.mocked(openFreshPage).mockReset();
    vi.mocked(reloadPage).mockReset();
    window.history.replaceState(null, "", "/notes?tag=a");
});

function Greeting() {
    return <h1>Hello, {useAccount().name}</h1>;
}

function openPage(children?: React.ReactNode) {
    return render(
        <LoginWatcher account={asha}>
            <Greeting />
            {children}
        </LoginWatcher>,
        { wrapper: QueryProvider },
    );
}

/** The user was in another tab or program, and looks at this page again. */
function comeBack() {
    act(() => {
        document.dispatchEvent(
            new Event("visibilitychange", { bubbles: true }),
        );
    });
}

test("the page knows the user without a request", () => {
    const requests = fakeBackend();

    openPage();

    expect(screen.getByRole("heading")).toHaveTextContent("Hello, Asha");
    expect(requests).toEqual([]);
});

test("a new name shows when the user comes back", async () => {
    fakeBackend({ status: 200, body: { ...asha, name: "Asha Rao" } });
    openPage();

    comeBack();

    expect(
        await screen.findByRole("heading", { name: "Hello, Asha Rao" }),
    ).toBeVisible();
});

test("an ended login shows a message, and the page stays", async () => {
    fakeBackend(loginNeeded);
    openPage(<input aria-label="Note" defaultValue="My text" />);

    comeBack();

    const dialog = await screen.findByRole("dialog", {
        name: "Your login has ended",
    });
    expect(dialog).toBeVisible();
    expect(screen.getByRole("link", { name: "Log in" })).toHaveAttribute(
        "href",
        "/login?next=%2Fnotes%3Ftag%3Da",
    );
    expect(screen.getByLabelText("Note")).toHaveValue("My text");
});

test("the user can close the message to copy text, and it comes back later", async () => {
    fakeBackend(loginNeeded, loginNeeded);
    const user = userEvent.setup();
    openPage();

    comeBack();
    await user.click(await screen.findByRole("button", { name: "Not now" }));

    await waitFor(() =>
        expect(screen.queryByRole("dialog")).not.toBeInTheDocument(),
    );

    comeBack();

    expect(await screen.findByRole("dialog")).toBeVisible();
});

test("the message goes away when the user has logged in again in another tab", async () => {
    fakeBackend(loginNeeded, { status: 200, body: asha });
    openPage();

    comeBack();
    await screen.findByRole("dialog");
    comeBack();

    await waitFor(() =>
        expect(screen.queryByRole("dialog")).not.toBeInTheDocument(),
    );
});

test("a request of the page can also find out that the login has ended", async () => {
    const requests = fakeBackend(loginNeeded, loginNeeded);

    function Notes() {
        const notes = useQuery({
            queryKey: ["notes"],
            queryFn: () => api.get("/accounts/me"),
        });

        return <p>{notes.status}</p>;
    }

    openPage(<Notes />);

    expect(await screen.findByRole("dialog")).toBeVisible();
    // The page asked once, and the check of the login once.
    expect(requests).toHaveLength(2);
});

test("so can saving something", async () => {
    const requests = fakeBackend(loginNeeded, loginNeeded);

    function SaveButton() {
        const save = useMutation({
            mutationFn: () => api.post("/auth/logout"),
        });

        return <button onClick={() => save.mutate()}>Save</button>;
    }

    openPage(<SaveButton />);
    await userEvent.click(screen.getByRole("button", { name: "Save" }));

    expect(await screen.findByRole("dialog")).toBeVisible();
    expect(requests).toHaveLength(2);
});

test("a lost connection does not look like an ended login", async () => {
    const requests = fakeBackend(
        "no connection",
        "no connection",
        "no connection",
    );
    openPage();

    comeBack();

    await waitFor(() => expect(requests).toHaveLength(3), { timeout: 5000 });
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(screen.getByRole("heading")).toBeVisible();
});

test("the data of the last user disappears when someone else has logged in", async () => {
    fakeBackend({ status: 200, body: ravi });
    openPage();

    comeBack();

    await waitFor(() => expect(reloadPage).toHaveBeenCalledOnce());
    expect(screen.queryByRole("heading")).not.toBeInTheDocument();
});

test("a logout in another tab closes this page too", async () => {
    openPage();

    (await openAnotherTab()).tellOtherTabsAboutLogout();

    await waitFor(() => expect(openFreshPage).toHaveBeenCalledWith("/login"));
});

test("a page that the browser kept for the Back button loads again", () => {
    openPage();

    const back = new Event("pageshow");
    Object.assign(back, { persisted: true });
    act(() => void window.dispatchEvent(back));

    expect(reloadPage).toHaveBeenCalledOnce();
});
