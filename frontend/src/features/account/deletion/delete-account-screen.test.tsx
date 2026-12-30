import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { LoginWatcher } from "@/features/account/session/login-watcher";
import { openFreshPage } from "@/lib/fresh-page";
import { privateStorage, saveBeforeLogout } from "@/lib/private-storage";
import { asha } from "@/test/asha";
import { fakeBackend } from "@/test/fake-backend";
import { answerWithoutAccess, nothingShared } from "@/test/no-access";
import { openAnotherTab } from "@/test/open-another-tab";
import { DeleteAccountScreen } from "./delete-account-screen";

vi.mock("@/lib/fresh-page");
vi.mock("@/test/no-access", { spy: true });

beforeEach(() => vi.mocked(openFreshPage).mockReset());

function openPage(hasPassword = true) {
    render(
        <LoginWatcher account={{ ...asha, hasPassword }}>
            <DeleteAccountScreen />
        </LoginWatcher>,
        { wrapper: QueryProvider },
    );

    return userEvent.setup();
}

const button = (name: string) => screen.getByRole("button", { name });

const deleted = {
    status: 200,
    body: { restorableUntil: new Date().toISOString() },
};

test("says what happens and offers a copy before it asks for the password", () => {
    fakeBackend();
    openPage();

    const names = screen
        .getAllByRole("heading", { level: 2 })
        .map((heading) => heading.textContent);

    expect(names).toEqual(["What happens", "Keep a copy", "Delete it"]);
    expect(screen.getByText("asha@example.com")).toBeVisible();
    expect(button("Download my data")).toBeVisible();

    // The page is for reading first, so nothing takes the focus.
    expect(document.body).toHaveFocus();
});

test("warns when other people lose something", async () => {
    const goa = {
        kind: "COLLECTION" as const,
        itemId: "goa",
        name: "Trip to Goa",
        hasLink: false,
        canVisitorsEdit: false,
        people: 4,
        isClosed: false,
    };
    vi.mocked(answerWithoutAccess).mockReturnValueOnce(
        Response.json({
            ...nothingShared,
            items: [
                goa,
                // Nobody opens this one now, so nobody loses it.
                { ...goa, itemId: "old", isClosed: true },
            ],
            people: 4,
        }),
    );
    fakeBackend();
    openPage();

    expect(
        await screen.findByRole("heading", {
            name: "It ends for 4 other people too",
        }),
    ).toBeVisible();
    expect(
        screen.getByText(/They lose 1 thing of yours, such as “Trip to Goa”/),
    ).toBeVisible();
});

test("deletes the account and opens a page for people without a login", async () => {
    const requests = fakeBackend(deleted);
    const user = openPage();

    await user.type(screen.getByLabelText("Current password"), "secret");
    await user.click(button("Delete my account"));

    await waitFor(() =>
        expect(openFreshPage).toHaveBeenCalledExactlyOnceWith(
            "/account-deleted",
        ),
    );
    expect(requests).toEqual([
        { path: "/accounts/me/deletion", body: { currentPassword: "secret" } },
    ]);
});

test("saves an open text first, and leaves nothing in this browser", async () => {
    const steps: string[] = [];
    fakeBackend(deleted);
    localStorage.setItem("veryplace-private:note:1", "Trip");
    const forget = saveBeforeLogout(async () => void steps.push("saved"));
    vi.mocked(openFreshPage).mockImplementation(() => void steps.push("left"));
    const otherTab = vi.fn();
    const stop = (await openAnotherTab()).onLogoutInAnotherTab(otherTab);
    const user = openPage();

    await user.type(screen.getByLabelText("Current password"), "secret");
    await user.click(button("Delete my account"));

    await waitFor(() => expect(steps).toEqual(["saved", "left"]));
    await waitFor(() => expect(otherTab).toHaveBeenCalledOnce());
    expect(privateStorage.names()).toEqual([]);

    forget();
    stop();
});

test("needs the username when there is no password", async () => {
    const requests = fakeBackend(
        {
            status: 400,
            body: { code: "WRONG_USERNAME", detail: "That is another name." },
        },
        deleted,
    );
    const user = openPage(false);

    await user.type(screen.getByLabelText("Your username"), "ravi");
    await user.click(button("Delete my account"));
    expect(await screen.findByText("That is another name.")).toBeVisible();
    expect(openFreshPage).not.toHaveBeenCalled();

    await user.clear(screen.getByLabelText("Your username"));
    await user.type(screen.getByLabelText("Your username"), "asha");
    await user.click(button("Delete my account"));

    await waitFor(() => expect(openFreshPage).toHaveBeenCalled());
    expect(requests[1].body).toEqual({ username: "asha" });
});

test("a wrong password deletes nothing", async () => {
    fakeBackend({
        status: 400,
        body: { code: "WRONG_CURRENT_PASSWORD", detail: "This is not right." },
    });
    const user = openPage();

    await user.click(button("Delete my account"));
    expect(screen.getByLabelText("Current password")).toHaveFocus();

    await user.type(screen.getByLabelText("Current password"), "wrong one");
    await user.click(button("Delete my account"));

    expect(await screen.findByText("This is not right.")).toBeVisible();
    expect(openFreshPage).not.toHaveBeenCalled();
    expect(button("Delete my account")).toBeEnabled();
});
