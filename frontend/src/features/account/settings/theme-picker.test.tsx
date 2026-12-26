import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { LoginWatcher } from "@/features/account/session/login-watcher";
import { usualAccount } from "@/test/asha";
import { fakeBackend } from "@/test/fake-backend";
import { AccountTheme } from "./account-theme";
import { ThemePicker } from "./theme-picker";

const page = document.documentElement;

function openThemePicker() {
    render(
        <LoginWatcher
            account={{
                id: "1",
                name: "Asha",
                email: "asha@example.com",
                username: "asha",
                hasPassword: true,
                ...usualAccount,
            }}
        >
            <AccountTheme />
            <ThemePicker />
        </LoginWatcher>,
        { wrapper: QueryProvider },
    );

    const themes = screen.getByRole("group", { name: "Theme" });

    return {
        user: userEvent.setup(),
        light: within(themes).getByRole("radio", { name: "Light" }),
        dark: within(themes).getByRole("radio", { name: "Dark" }),
    };
}

const answer = (theme: string | null) => ({ status: 200, body: { theme } });

test("shows the theme that the user sees now", () => {
    fakeBackend(answer(null));

    const { light, dark } = openThemePicker();

    expect(light).toBeChecked();
    expect(dark).not.toBeChecked();
});

test("a click changes the page at once and saves the theme", async () => {
    const requests = fakeBackend(answer("light"), answer("dark"));
    const { user, dark } = openThemePicker();

    await user.click(dark);

    expect(dark).toBeChecked();
    expect(page).toHaveClass("dark");
    await waitFor(() =>
        expect(requests).toContainEqual({
            path: "/accounts/me/settings",
            body: { theme: "dark" },
        }),
    );
    expect(screen.queryByRole("alert")).not.toBeInTheDocument();
});

test("the arrow keys change the theme too", async () => {
    fakeBackend(answer("light"), answer("dark"));
    const { user, light, dark } = openThemePicker();

    await user.tab();
    expect(light).toHaveFocus();
    await user.keyboard("{ArrowRight}");

    expect(dark).toHaveFocus();
    expect(page).toHaveClass("dark");
});

test("the user can keep the theme that comes from the device", async () => {
    const requests = fakeBackend(answer(null), answer("light"));
    const { user, light } = openThemePicker();
    expect(light).toBeChecked();

    await user.click(light);

    expect(page).toHaveAttribute("data-theme", "light");
    await waitFor(() =>
        expect(requests).toContainEqual({
            path: "/accounts/me/settings",
            body: { theme: "light" },
        }),
    );
});

test("says when the account does not have the theme yet", async () => {
    fakeBackend(answer("light"), "no connection", answer("dark"));
    const { user, dark } = openThemePicker();

    await user.click(dark);

    expect(await screen.findByRole("alert")).toHaveTextContent(
        "Not saved in your account yet",
    );
    expect(page).toHaveClass("dark");

    // Another click on the same theme tries again.
    await user.click(dark);

    await waitFor(() =>
        expect(screen.queryByRole("alert")).not.toBeInTheDocument(),
    );
});
