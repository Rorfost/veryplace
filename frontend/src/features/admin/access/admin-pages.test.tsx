import { render, screen } from "@testing-library/react";
import { expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import {
    getLoginState,
    type LoginState,
} from "@/features/account/session/login-state";
import { asha } from "@/test/asha";
import { fakeBackend } from "@/test/fake-backend";
import { AdminPages } from "./admin-pages";

vi.mock("@/features/account/session/login-state");

vi.mock("next/navigation", () => ({
    // The real one also stops the page with an error.
    notFound: () => {
        throw new Error("Page not found");
    },
}));

const admin = { ...asha, isAdmin: true };

async function openAdminPageAs(state: LoginState) {
    vi.mocked(getLoginState).mockResolvedValue(state);

    render(await AdminPages({ children: <p>All users</p> }), {
        wrapper: QueryProvider,
    });
}

test.each([
    { status: "logged out" },
    { status: "logged in", account: asha },
] as const)("for everybody else, the page does not exist ($status)", (state) =>
    expect(openAdminPageAs(state)).rejects.toThrow("Page not found"),
);

test("the admin sees the page when the area is open", async () => {
    // First for the theme, then for the area.
    fakeBackend(
        { status: 200, body: { theme: "dark" } },
        {
            status: 200,
            body: { openUntil: new Date(Date.now() + 60_000).toISOString() },
        },
    );

    await openAdminPageAs({ status: "logged in", account: admin });

    expect(await screen.findByText("All users")).toBeVisible();
});

test("without an answer of the backend, the page says so", async () => {
    await openAdminPageAs({ status: "unknown" });

    expect(
        screen.getByRole("heading", { name: "VeryPlace is not available" }),
    ).toBeVisible();
    expect(screen.queryByText("All users")).not.toBeInTheDocument();
});
