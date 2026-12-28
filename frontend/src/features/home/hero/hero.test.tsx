import { act, render, screen } from "@testing-library/react";
import { expect, test } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { Hero } from "./hero";

async function openHero(isLoggedIn: boolean, isGuestSharingOn: boolean) {
    await act(async () => {
        render(
            <Hero
                isLoggedIn={Promise.resolve(isLoggedIn)}
                isGuestSharingOn={isGuestSharingOn}
            />,
            { wrapper: QueryProvider },
        );
    });
}

const field = () => screen.queryByLabelText("Something to share right now?");

test("a visitor can share something at once", async () => {
    await openHero(false, true);

    expect(field()).toBeVisible();
});

test.each([
    ["is logged in", true, true],
    ["comes while it is off", false, false],
])("there is no field for somebody who %s", async (_, isLoggedIn, isOn) => {
    await openHero(isLoggedIn, isOn);

    expect(field()).toBeNull();
    expect(screen.getByRole("link", { name: "Get started" })).toBeVisible();
});
