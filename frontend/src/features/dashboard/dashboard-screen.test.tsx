import { render, screen } from "@testing-library/react";
import { expect, test } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { LoginWatcher } from "@/features/account/session/login-watcher";
import { usualAccount } from "@/test/asha";
import { DashboardScreen } from "./dashboard-screen";

test("greets the user with the first name", () => {
    render(
        <LoginWatcher
            account={{
                id: "1",
                name: "Asha Rao",
                email: "asha@example.com",
                username: "asha",
                hasPassword: true,
                ...usualAccount,
            }}
        >
            <DashboardScreen />
        </LoginWatcher>,
        { wrapper: QueryProvider },
    );

    expect(screen.getByRole("heading", { name: "Hello, Asha" })).toBeVisible();
});
