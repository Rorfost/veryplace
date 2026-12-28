import { Activity } from "react";
import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { LoginWatcher } from "@/features/account/session/login-watcher";
import { usualAccount } from "@/test/asha";
import { fakeBackend } from "@/test/fake-backend";
import { SettingsScreen } from "./settings-screen";

const asha = {
    id: "1",
    name: "Asha",
    email: "asha@example.com",
    username: "asha",
    hasPassword: true,
    ...usualAccount,
};

const device = (id: string, browser: string, current: boolean) => ({
    id,
    browser,
    system: "Windows",
    lastUsedAt: new Date().toISOString(),
    current,
});

const settings = {
    status: 200,
    body: { theme: null, timeZone: "Asia/Kolkata" },
};

const nothingWaits = {
    status: 200,
    body: { newEmail: null, nextChangeAt: null },
};

test("after a new password, only this device is in the list and no email waits", async () => {
    fakeBackend(
        settings,
        {
            status: 200,
            body: { newEmail: "new@example.com", nextChangeAt: null },
        },
        {
            status: 200,
            body: [device("1", "Chrome", true), device("2", "Firefox", false)],
        },
        { status: 204 },
        // This device has a new login, so its ID is new too.
        { status: 200, body: [device("3", "Chrome", true)] },
        nothingWaits,
    );
    const user = userEvent.setup();

    render(
        <LoginWatcher account={asha}>
            <SettingsScreen />
        </LoginWatcher>,
        { wrapper: QueryProvider },
    );
    const devices = screen.getByRole("region", { name: "Devices" });
    expect(
        await within(devices).findByText("Firefox on Windows"),
    ).toBeVisible();
    expect(screen.getByText("Waiting for new@example.com")).toBeVisible();

    const password = screen.getByRole("region", { name: "Password" });
    const changePassword = () =>
        within(password).getByRole("button", { name: "Change password" });

    await user.click(changePassword());
    await user.type(screen.getByLabelText("Current password"), "old secret");
    await user.type(screen.getByLabelText("New password"), "new secret");
    await user.click(changePassword());

    await waitFor(() =>
        expect(within(devices).getAllByRole("listitem")).toHaveLength(1),
    );
    expect(within(devices).getByText("This device")).toBeVisible();
    expect(
        await screen.findByRole("button", { name: "Change email" }),
    ).toBeVisible();
});

test.each(["Change email", "Change password"])(
    "a typed password is gone after leaving the page (%s)",
    async (form) => {
        const devices = { status: 200, body: [device("1", "Chrome", true)] };
        const answers = [settings, nothingWaits, devices];
        fakeBackend(...answers, ...answers);
        const user = userEvent.setup();

        // This is how Next.js hides a page and shows it again.
        const page = (mode: "visible" | "hidden") => (
            <LoginWatcher account={asha}>
                <Activity mode={mode}>
                    <SettingsScreen />
                </Activity>
            </LoginWatcher>
        );

        const { rerender } = render(page("visible"), {
            wrapper: QueryProvider,
        });
        await user.click(screen.getByRole("button", { name: form }));
        await user.type(screen.getByLabelText("Current password"), "my secret");

        rerender(page("hidden"));

        await waitFor(() =>
            expect(
                screen.queryByLabelText("Current password"),
            ).not.toBeInTheDocument(),
        );

        rerender(page("visible"));
        expect(screen.getByRole("button", { name: form })).toBeVisible();
    },
);

test("other pages can link to the password and the devices", async () => {
    fakeBackend(settings, nothingWaits, {
        status: 200,
        body: [device("1", "Chrome", true)],
    });

    render(
        <LoginWatcher account={asha}>
            <SettingsScreen />
        </LoginWatcher>,
        { wrapper: QueryProvider },
    );

    expect(screen.getByRole("region", { name: "Password" })).toHaveAttribute(
        "id",
        "password",
    );
    expect(screen.getByRole("region", { name: "Devices" })).toHaveAttribute(
        "id",
        "devices",
    );
    expect(screen.getByRole("link", { name: "Show activity" })).toHaveAttribute(
        "href",
        "/settings/activity",
    );
    expect(await screen.findByText("This device")).toBeVisible();
});
