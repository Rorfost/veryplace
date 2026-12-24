import { render, screen } from "@testing-library/react";
import { expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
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

const loggedIn: LoginState = {
    status: "logged in",
    account: {
        id: "1",
        name: "Asha",
        email: "asha@example.com",
        username: "asha",
    },
};

function backendSays(state: LoginState) {
    vi.mocked(getLoginState).mockResolvedValue(state);
}

async function openPrivatePage() {
    render(await PrivatePages({ children: <p>My notes</p> }), {
        wrapper: QueryProvider,
    });
}

test("a user who is logged in sees the page", async () => {
    backendSays(loggedIn);

    await openPrivatePage();

    expect(screen.getByText("My notes")).toBeVisible();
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
