import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { LoginWatcher } from "@/features/account/session/login-watcher";
import { asha } from "@/test/asha";
import { fakeBackend } from "@/test/fake-backend";
import { AboutSection } from "./about-section";

const settings = (developerMode: boolean) => ({
    status: 200,
    body: { theme: null, timeZone: null, developerMode },
});

function openAbout(account = asha) {
    render(
        <LoginWatcher account={account}>
            <AboutSection />
        </LoginWatcher>,
        { wrapper: QueryProvider },
    );

    return userEvent.setup();
}

const version = () => screen.getByRole("button", { name: /^Version/ });

test("seven taps on the version turn developer mode on, and a button turns it off", async () => {
    const requests = fakeBackend(settings(true), settings(false));
    const user = openAbout();

    await user.click(version());
    await user.click(version());
    expect(screen.getByRole("status")).toBeEmptyDOMElement();

    await user.click(version());
    expect(screen.getByRole("status")).toHaveTextContent(
        "4 more taps, and you are a developer.",
    );

    for (let tap = 0; tap < 4; tap++) {
        await user.click(version());
    }

    expect(
        await screen.findByRole("link", { name: "Open developer mode" }),
    ).toHaveAttribute("href", "/developers/start");

    await user.click(screen.getByRole("button", { name: "Turn it off" }));

    await expect
        .poll(() => screen.queryByRole("link", { name: /developer mode/ }))
        .toBeNull();
    expect(requests.map(({ body }) => body)).toEqual([
        { developerMode: true },
        { developerMode: false },
    ]);
});

test("for the admin, developer mode is always on", () => {
    openAbout({ ...asha, isAdmin: true, isDeveloper: true });

    expect(
        screen.getByRole("link", { name: "Open developer mode" }),
    ).toBeVisible();
    expect(screen.queryByRole("button", { name: "Turn it off" })).toBeNull();
});
