import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { Toaster } from "@/components/ui/toast";
import { openFreshPage } from "@/lib/fresh-page";
import { fakeBackend } from "@/test/fake-backend";
import { LogOutButton } from "./log-out-button";
import { onLogoutInAnotherTab } from "./logout-signal";

vi.mock("@/lib/fresh-page");

beforeEach(() => void vi.mocked(openFreshPage).mockReset());

async function logOut() {
    render(
        <>
            <LogOutButton />
            <Toaster />
        </>,
        { wrapper: QueryProvider },
    );

    await userEvent.click(screen.getByRole("button", { name: "Log out" }));
}

test("logs out in every tab and opens the login page", async () => {
    const requests = fakeBackend({ status: 204 });
    const otherTab = vi.fn();
    const stop = onLogoutInAnotherTab(otherTab);

    await logOut();

    await waitFor(() => expect(openFreshPage).toHaveBeenCalledWith("/login"));
    await waitFor(() => expect(otherTab).toHaveBeenCalledOnce());
    expect(requests).toEqual([{ path: "/auth/logout", body: null }]);

    // A second click must not start before the login page is there.
    expect(screen.getByRole("button", { name: "Log out" })).toHaveAttribute(
        "aria-busy",
        "true",
    );

    stop();
});

test("says so when it did not work, because the user is still logged in", async () => {
    fakeBackend("no connection");
    const otherTab = vi.fn();
    const stop = onLogoutInAnotherTab(otherTab);

    await logOut();

    expect(
        await screen.findByText("You are still logged in"),
    ).toBeInTheDocument();
    expect(openFreshPage).not.toHaveBeenCalled();
    expect(otherTab).not.toHaveBeenCalled();

    stop();
});
