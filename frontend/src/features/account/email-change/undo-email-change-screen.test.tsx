import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, expect, test } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { fakeBackend } from "@/test/fake-backend";
import { fillIn } from "@/test/fill-in";
import { UndoEmailChangeScreen } from "./undo-email-change-screen";

beforeEach(() =>
    window.history.replaceState(null, "", "/undo-email-change#token=code-1"),
);

async function takeBack() {
    render(<UndoEmailChangeScreen />, { wrapper: QueryProvider });
    const user = userEvent.setup();

    await fillIn(user, "New password", "blue river");
    await user.click(screen.getByRole("button", { name: "Take account back" }));
}

test("a new password brings the account back", async () => {
    const requests = fakeBackend({ status: 204 });

    await takeBack();

    expect(
        await screen.findByRole("heading", {
            name: "Your account is yours again",
        }),
    ).toHaveFocus();
    expect(screen.getByRole("link", { name: "Log in" })).toHaveAttribute(
        "href",
        "/login",
    );
    expect(requests).toEqual([
        {
            path: "/auth/undo-email-change",
            body: { token: "code-1", newPassword: "blue river" },
        },
    ]);
});

test("an old link cannot be used", async () => {
    fakeBackend({
        status: 400,
        body: { code: "INVALID_UNDO_LINK", detail: "Not valid." },
    });

    await takeBack();

    expect(
        await screen.findByRole("heading", { name: "This link does not work" }),
    ).toHaveFocus();
    expect(screen.getByText(/only for 7 days/)).toBeVisible();
});

test("says when the old email belongs to another account now", async () => {
    fakeBackend({
        status: 409,
        body: { code: "EMAIL_USED", detail: "It belongs to another account." },
    });

    await takeBack();

    expect(await screen.findByRole("alert")).toHaveTextContent(
        "It belongs to another account.",
    );
});
