import { render, screen } from "@testing-library/react";
import userEvent, { type UserEvent } from "@testing-library/user-event";
import { beforeEach, expect, test } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { fakeBackend } from "@/test/fake-backend";
import { fillIn } from "@/test/fill-in";
import { ResetPasswordScreen } from "./reset-password-screen";

beforeEach(() => openAddress("/reset-password#token=code-1"));

function openAddress(address: string) {
    window.history.replaceState(null, "", address);
}

function openPage() {
    render(<ResetPasswordScreen />, { wrapper: QueryProvider });

    return userEvent.setup();
}

async function save(user: UserEvent, password = "blue river") {
    await fillIn(user, "New password", password);
    await user.click(screen.getByRole("button", { name: "Save password" }));
}

test("the code from the link and a new password change the password", async () => {
    const requests = fakeBackend({ status: 204 });
    const user = openPage();

    expect(window.location.href).toMatch(/\/reset-password$/);

    await save(user);

    expect(
        await screen.findByRole("heading", {
            name: "Your password is changed",
        }),
    ).toHaveFocus();
    expect(screen.getByRole("link", { name: "Log in" })).toHaveAttribute(
        "href",
        "/login",
    );
    expect(requests).toEqual([
        {
            path: "/auth/reset-password",
            body: { token: "code-1", newPassword: "blue river" },
        },
    ]);
});

test("a short password shows a message, without a request", async () => {
    const requests = fakeBackend();
    const user = openPage();

    await save(user, "12345");

    expect(await screen.findByText("Use at least 6 characters.")).toBeVisible();
    expect(screen.getByLabelText("New password")).toHaveFocus();
    expect(requests).toEqual([]);
});

test("after a leaked password, the user can choose another one", async () => {
    fakeBackend(
        {
            status: 400,
            body: {
                code: "LEAKED_PASSWORD",
                detail: "Choose another password.",
            },
        },
        { status: 204 },
    );
    const user = openPage();

    await save(user);

    expect(await screen.findByText("Choose another password.")).toBeVisible();
    expect(screen.getByLabelText("New password")).toBeInvalid();
    expect(screen.getByLabelText("New password")).toHaveFocus();

    await user.click(screen.getByRole("button", { name: "Save password" }));

    await screen.findByRole("heading", { name: "Your password is changed" });
});

test("a link that is too old leads to a new one", async () => {
    fakeBackend({
        status: 400,
        body: {
            code: "INVALID_RESET_LINK",
            detail: "This link is no longer valid. Ask for a new one.",
        },
    });
    const user = openPage();

    await save(user);

    expect(
        await screen.findByRole("heading", { name: "This link does not work" }),
    ).toHaveFocus();
    expect(
        screen.getByRole("link", { name: "Ask for a new link" }),
    ).toHaveAttribute("href", "/forgot-password");
});

test("without a code in the address, there is no form", () => {
    openAddress("/reset-password");
    openPage();

    expect(
        screen.getByRole("heading", { name: "This link does not work" }),
    ).toBeVisible();
    expect(screen.queryByLabelText("New password")).not.toBeInTheDocument();
});
