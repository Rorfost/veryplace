import { act, render, screen } from "@testing-library/react";
import { expect, test } from "vitest";
import { HeaderLinks } from "./header-links";

const names = () =>
    screen.queryAllByRole("link").map((link) => link.textContent);

async function openHeader(isLoggedIn: Promise<boolean>) {
    await act(async () => {
        render(<HeaderLinks isLoggedIn={isLoggedIn} />);
    });
}

test("a visitor can log in or create an account", async () => {
    await openHeader(Promise.resolve(false));

    expect(names()).toEqual(["Log in", "Create your account"]);
});

test("a user who is logged in can open the app", async () => {
    await openHeader(Promise.resolve(true));

    expect(names()).toEqual(["Open VeryPlace"]);
    expect(screen.getByRole("link")).toHaveAttribute("href", "/dashboard");
});
