import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { Toaster } from "@/components/ui/toast";
import { openFreshPage } from "@/lib/fresh-page";
import { fakeBackend } from "@/test/fake-backend";
import { openAnotherTab } from "@/test/open-another-tab";
import { useLogOut } from "./log-out";

vi.mock("@/lib/fresh-page");

beforeEach(() => void vi.mocked(openFreshPage).mockReset());

function LogOutButton() {
    const { logOut, isLeaving } = useLogOut();

    return (
        <button onClick={logOut} aria-busy={isLeaving}>
            Log out
        </button>
    );
}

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
    const stop = (await openAnotherTab()).onLogoutInAnotherTab(otherTab);

    await logOut();

    await waitFor(() => expect(openFreshPage).toHaveBeenCalledWith("/login"));
    await waitFor(() => expect(otherTab).toHaveBeenCalledOnce());
    expect(requests).toEqual([{ path: "/auth/logout", body: null }]);

    // A second click does nothing while the login page opens.
    await userEvent.click(screen.getByRole("button", { name: "Log out" }));
    expect(screen.getByRole("button")).toHaveAttribute("aria-busy", "true");
    expect(requests).toHaveLength(1);

    stop();
});

test("says so when it did not work, because the user is still logged in", async () => {
    fakeBackend("no connection");
    const otherTab = vi.fn();
    const stop = (await openAnotherTab()).onLogoutInAnotherTab(otherTab);

    await logOut();

    expect(
        await screen.findByText("You are still logged in"),
    ).toBeInTheDocument();
    expect(openFreshPage).not.toHaveBeenCalled();
    expect(otherTab).not.toHaveBeenCalled();

    stop();
});
