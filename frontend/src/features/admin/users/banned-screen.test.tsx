import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { Toaster } from "@/components/ui/toast";
import { fakeBackend } from "@/test/fake-backend";
import { BannedScreen } from "./banned-screen";

vi.mock("next/navigation", () => ({
    usePathname: () => "/admin/users/banned",
}));

const names = (...usernames: string[]) => ({
    status: 200,
    body: usernames.map((username) => ({
        username,
        bannedAt: new Date().toISOString(),
    })),
});

function openNames() {
    render(
        <>
            <BannedScreen />
            <Toaster />
        </>,
        { wrapper: QueryProvider },
    );

    return userEvent.setup();
}

test("bans a name, and allows it again", async () => {
    const requests = fakeBackend(
        names(),
        { status: 204 },
        names("fake_bank"),
        { status: 204 },
        names(),
    );
    const user = openNames();
    await screen.findByText(/No name is banned/);

    await user.type(screen.getByLabelText("Ban a name"), "Fake_Bank");
    await user.click(screen.getByRole("button", { name: "Ban" }));

    await user.click(
        await screen.findByRole("button", { name: "Allow fake_bank" }),
    );

    await screen.findByText(/No name is banned/);
    expect(requests.map(({ path }) => path)).toEqual([
        "/admin/banned-usernames",
        "/admin/banned-usernames/fake_bank",
        "/admin/banned-usernames",
        "/admin/banned-usernames/fake_bank",
        "/admin/banned-usernames",
    ]);
});

test("a name of a user stays, and the page says why", async () => {
    fakeBackend(names(), {
        status: 409,
        body: {
            code: "USERNAME_IN_USE",
            detail: "A user has this username.",
        },
    });
    const user = openNames();

    await user.type(screen.getByLabelText("Ban a name"), "asha");
    await user.click(screen.getByRole("button", { name: "Ban" }));

    expect(await screen.findByText("A user has this username.")).toBeVisible();
});
