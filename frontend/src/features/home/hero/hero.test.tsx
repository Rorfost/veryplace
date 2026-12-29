import { act, render, screen } from "@testing-library/react";
import { expect, test } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { Hero } from "./hero";

async function openHero(
    isLoggedIn: boolean,
    isGuestSharingOn: boolean | Promise<boolean>,
) {
    await act(async () => {
        render(
            <Hero
                isLoggedIn={Promise.resolve(isLoggedIn)}
                isGuestSharingOn={Promise.resolve(isGuestSharingOn)}
            />,
            { wrapper: QueryProvider },
        );
    });
}

const field = () => screen.queryByLabelText("Something to share right now?");
const hint = () => screen.queryByText(/You need no account/);

test("a visitor can share something at once", async () => {
    await openHero(false, true);

    expect(field()).toBeVisible();
    expect(hint()).toBeVisible();
});

test("only the field waits for a slow backend", async () => {
    const noAnswerYet = new Promise<boolean>(() => {});
    await openHero(false, noAnswerYet);

    expect(field()).toBeNull();
    expect(hint()).toBeVisible();
    expect(screen.getByRole("link", { name: "Get started" })).toBeVisible();
});

test("a user who is logged in does not read that no account is needed", async () => {
    await openHero(true, true);

    expect(hint()).toBeNull();
});

test.each([
    ["is logged in", true, true],
    ["comes while it is off", false, false],
])("there is no field for somebody who %s", async (_, isLoggedIn, isOn) => {
    await openHero(isLoggedIn, isOn);

    expect(field()).toBeNull();
    expect(screen.getByRole("link", { name: "Get started" })).toBeVisible();
});
