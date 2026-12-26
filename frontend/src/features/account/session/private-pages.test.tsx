import { render, screen, waitFor } from "@testing-library/react";
import { expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { usualAccount } from "@/test/asha";
import { fakeBackend } from "@/test/fake-backend";
import { getLoginState, type LoginState } from "./login-state";
import { PrivatePages } from "./private-pages";

vi.mock("./login-state");

vi.mock("next/headers", () => ({
    headers: async () => new Headers({ "x-page": "/notes?tag=a" }),
}));

vi.mock("next/navigation", () => ({
    // The real one also stops the page with an error.
    redirect: (address: string) => {
        throw new Error(`Opens ${address}`);
    },
}));

const asha = {
    id: "1",
    name: "Asha",
    email: "asha@example.com",
    username: "asha",
    hasPassword: true,
    ...usualAccount,
};

function backendSays(state: LoginState) {
    vi.mocked(getLoginState).mockResolvedValue(state);
}

async function openPrivatePage() {
    render(await PrivatePages({ children: <p>My notes</p> }), {
        wrapper: QueryProvider,
    });
}

test("a user who is logged in sees the page, in the theme of the account", async () => {
    fakeBackend({ status: 200, body: { theme: "dark" } });
    backendSays({ status: "logged in", account: asha });

    await openPrivatePage();

    expect(screen.getByText("My notes")).toBeVisible();
    await waitFor(() => expect(document.documentElement).toHaveClass("dark"));
});

test("a user without a username has to choose one before every page", async () => {
    // For the settings and for the suggestion.
    fakeBackend("no answer yet", "no answer yet");
    backendSays({
        status: "logged in",
        account: { ...asha, username: null },
    });

    await openPrivatePage();

    expect(
        screen.getByRole("heading", { name: "Choose your username" }),
    ).toBeVisible();
    expect(screen.queryByText("My notes")).not.toBeInTheDocument();
});

test("a visitor goes to the login page, which remembers the page", async () => {
    backendSays({ status: "logged out" });

    await expect(openPrivatePage()).rejects.toThrow(
        "Opens /login?next=%2Fnotes%3Ftag%3Da",
    );
});

test("without an answer of the backend, nobody has to log in again", async () => {
    backendSays({ status: "unknown" });

    await openPrivatePage();

    expect(
        screen.getByRole("heading", { name: "VeryPlace is not available" }),
    ).toBeVisible();
    expect(screen.queryByText("My notes")).not.toBeInTheDocument();
});
