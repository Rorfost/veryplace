import { render, screen } from "@testing-library/react";
import { expect, test } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { LoginWatcher } from "@/features/account/session/login-watcher";
import { DashboardScreen } from "./dashboard-screen";

test("greets the user with the first name", () => {
    render(
        <LoginWatcher
            account={{ id: "1", name: "Asha Rao", email: "asha@example.com" }}
        >
            <DashboardScreen />
        </LoginWatcher>,
        { wrapper: QueryProvider },
    );

    expect(screen.getByRole("heading", { name: "Hello, Asha" })).toBeVisible();
    expect(screen.getByText("Logged in as asha@example.com")).toBeVisible();
    expect(screen.getByRole("button", { name: "Log out" })).toBeVisible();
});
