import { act, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { useQuery } from "@tanstack/react-query";
import { afterEach, beforeEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { LoginWatcher } from "@/features/account/session/login-watcher";
import { api } from "@/lib/api-client";
import { reloadPage } from "@/lib/fresh-page";
import { asha } from "@/test/asha";
import { fakeBackend } from "@/test/fake-backend";
import { fillIn } from "@/test/fill-in";
import { AdminGate } from "./admin-gate";
import { AdminShell } from "../shell/admin-shell";

vi.mock("next/navigation", () => ({ usePathname: () => "/admin" }));
vi.mock("@/lib/fresh-page");

beforeEach(() => void vi.mocked(reloadPage).mockReset());
afterEach(() => void vi.useRealTimers());

const LOCKED = { status: 200, body: { openUntil: null } };

const openFor = (minutes: number) => ({
    status: 200,
    body: { openUntil: new Date(Date.now() + minutes * 60_000).toISOString() },
});

function openArea(children: React.ReactNode, hasPassword = true) {
    render(
        <LoginWatcher account={{ ...asha, isAdmin: true, hasPassword }}>
            <AdminGate>{children}</AdminGate>
        </LoginWatcher>,
        { wrapper: QueryProvider },
    );
}

const page = () => screen.queryByText("All users");

test("a locked area opens with the password and the code", async () => {
    const requests = fakeBackend(LOCKED, openFor(30));
    const user = userEvent.setup();
    openArea(
        <main id="page" tabIndex={-1}>
            All users
        </main>,
    );

    expect(await screen.findByLabelText("Current password")).toHaveFocus();
    expect(page()).not.toBeInTheDocument();

    await fillIn(user, "Current password", "my password");
    // This is how many apps show it.
    await fillIn(user, "Code", "123 456");
    await user.click(screen.getByRole("button", { name: "Open" }));

    await waitFor(() => expect(page()).toHaveFocus());
    expect(requests).toEqual([
        { path: "/admin/access", body: null },
        {
            path: "/admin/access",
            body: { password: "my password", code: "123456" },
        },
    ]);
    expect(reloadPage).not.toHaveBeenCalled();
});

test("the form checks the code before it asks the backend", async () => {
    const requests = fakeBackend(LOCKED);
    const user = userEvent.setup();
    openArea(<p>All users</p>);
    await screen.findByLabelText("Code");

    await fillIn(user, "Code", "12345");
    await user.click(screen.getByRole("button", { name: "Open" }));

    expect(
        await screen.findByText("Enter the 6 digits from your app."),
    ).toBeVisible();
    expect(screen.getByText("Enter your password.")).toBeVisible();
    expect(requests).toHaveLength(1);
});

test("a wrong password or code keeps the area locked", async () => {
    const detail = "The password or the code is wrong.";
    fakeBackend(LOCKED, {
        status: 400,
        body: { code: "WRONG_ADMIN_LOGIN", detail },
    });
    const user = userEvent.setup();
    openArea(<p>All users</p>);
    await screen.findByLabelText("Code");

    await fillIn(user, "Current password", "wrong");
    await fillIn(user, "Code", "123456");
    await user.click(screen.getByRole("button", { name: "Open" }));

    expect(await screen.findByText(detail)).toBeVisible();
    expect(page()).not.toBeInTheDocument();
});

test("without a password, the page says where to choose one", async () => {
    fakeBackend(LOCKED);
    openArea(<p>All users</p>, false);

    expect(
        await screen.findByRole("link", { name: "Go to the settings" }),
    ).toHaveAttribute("href", "/settings");
    expect(screen.queryByLabelText("Code")).not.toBeInTheDocument();
});

test("the page goes away by itself when the area locks", async () => {
    vi.useFakeTimers({ shouldAdvanceTime: true });
    fakeBackend(openFor(30), openFor(5), LOCKED);
    openArea(<p>All users</p>);
    await waitFor(() => expect(page()).toBeVisible());

    // The admin used the area in the meantime, so it is still open.
    await act(() => vi.advanceTimersByTimeAsync(30 * 60_000));
    expect(page()).toBeVisible();

    await act(() => vi.advanceTimersByTimeAsync(5 * 60_000));

    expect(page()).not.toBeInTheDocument();
    expect(reloadPage).toHaveBeenCalledOnce();
});

test("the page goes away when a request finds the area locked", async () => {
    function Users() {
        const { error } = useQuery({
            queryKey: ["admin", "users"],
            queryFn: () => api.get("/admin/overview"),
        });

        return <p>{error ? "No users" : "All users"}</p>;
    }

    fakeBackend(
        openFor(30),
        {
            status: 403,
            body: { code: "ADMIN_LOCKED", detail: "The area is locked." },
        },
        LOCKED,
    );
    openArea(<Users />);

    await waitFor(() => expect(reloadPage).toHaveBeenCalledOnce());
    expect(page()).not.toBeInTheDocument();
});

test("the admin locks the area", async () => {
    const requests = fakeBackend(openFor(30), { status: 204 });
    const user = userEvent.setup();
    openArea(<AdminShell>All users</AdminShell>);

    const [lock] = await screen.findAllByRole("button", { name: "Lock" });
    await user.click(lock!);

    await waitFor(() => expect(reloadPage).toHaveBeenCalledOnce());
    expect(requests).toHaveLength(2);
    expect(
        screen.queryByRole("button", { name: "Lock" }),
    ).not.toBeInTheDocument();
});
