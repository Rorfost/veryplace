import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { Toaster } from "@/components/ui/toast";
import { openFreshPage } from "@/lib/fresh-page";
import { privateStorage, saveBeforeLogout } from "@/lib/private-storage";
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

/** Without "privateStorage", because an earlier logout in this file closed it. */
const keepText = () => localStorage.setItem("veryplace-private:note:1", "Trip");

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

test("saves an open text first", async () => {
    const steps: string[] = [];
    fakeBackend({ status: 204 });
    keepText();
    const forget = saveBeforeLogout(async () => {
        steps.push("saved");
        privateStorage.remove("note:1");
    });
    vi.mocked(openFreshPage).mockImplementation(() => {
        steps.push("left");
    });

    await logOut();

    await waitFor(() => expect(steps).toEqual(["saved", "left"]));
    forget();
});

test("asks before it deletes a text that nobody could save", async () => {
    const requests = fakeBackend({ status: 204 });
    keepText();

    await logOut();

    const anyway = await screen.findByRole("button", {
        name: "Log out anyway",
    });
    expect(requests).toEqual([]);
    expect(privateStorage.names()).toEqual(["note:1"]);
    expect(screen.getByRole("button", { name: "Log out" })).toHaveAttribute(
        "aria-busy",
        "false",
    );

    await userEvent.click(anyway);

    await waitFor(() => expect(openFreshPage).toHaveBeenCalledWith("/login"));
    expect(requests).toHaveLength(1);
    expect(privateStorage.names()).toEqual([]);
});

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
