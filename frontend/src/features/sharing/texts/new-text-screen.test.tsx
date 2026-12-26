import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { LoginWatcher } from "@/features/account/session/login-watcher";
import { asha } from "@/test/asha";
import { fakeBackend } from "@/test/fake-backend";
import { fillIn } from "@/test/fill-in";
import { someText } from "@/test/some-text";
import { NewTextScreen } from "./new-text-screen";

function openPage() {
    render(
        <LoginWatcher account={asha}>
            <NewTextScreen />
        </LoginWatcher>,
        { wrapper: QueryProvider },
    );

    return userEvent.setup();
}

const press = (name: string) => screen.getByRole("button", { name });

test("shares a text and shows its link", async () => {
    const requests = fakeBackend({ status: 201, body: someText });
    const user = openPage();

    await fillIn(user, "Your text", "  Passport");
    await user.click(press("Share text"));

    expect(await screen.findByText("Your text is ready")).toBeVisible();
    expect(screen.getByText("veryplace.example/s/t3xt9abc")).toBeVisible();
    expect(press("Copy link")).toHaveFocus();
    expect(screen.getByRole("link", { name: "Change text" })).toHaveAttribute(
        "href",
        `/texts/${someText.id}`,
    );

    // The spaces at the start stay, because they mean something in code.
    expect(requests[0]).toEqual({
        path: "/texts",
        body: { content: "  Passport", format: "PLAIN" },
    });

    await user.click(press("Create another"));
    expect(screen.getByLabelText("Your text")).toHaveValue("");
    expect(screen.getByLabelText("Your text")).toHaveFocus();
});

test("shares code with a title and options", async () => {
    const requests = fakeBackend({ status: 201, body: someText });
    const user = openPage();

    await user.click(screen.getByRole("radio", { name: "Code" }));
    expect(screen.getByLabelText("Your text")).toHaveAttribute("wrap", "off");

    await fillIn(user, "Your text", "npm start");
    await fillIn(user, "Title", " Start ");
    await user.click(press("Options"));
    await fillIn(user, "Name", "start");
    await fillIn(user, "Open limit", "5");
    await user.click(press("Share text"));

    await screen.findByText("Your text is ready");
    expect(requests[0].body).toEqual({
        content: "npm start",
        title: "Start",
        format: "CODE",
        name: "start",
        maxOpens: 5,
    });
});

test("needs a text that is not only spaces", async () => {
    const requests = fakeBackend();
    const user = openPage();

    await fillIn(user, "Your text", "   ");
    await user.click(press("Share text"));

    expect(await screen.findByText("Enter a text.")).toBeVisible();
    expect(screen.getByLabelText("Your text")).toHaveFocus();
    expect(requests).toHaveLength(0);
});

test("says how long a text is when it is too long", async () => {
    fakeBackend();
    const user = openPage();

    await user.click(screen.getByLabelText("Your text"));
    await user.paste("a".repeat(100_001));
    await user.click(press("Share text"));

    expect(
        await screen.findByText(
            "Use at most 100,000 characters. You have 100,001.",
        ),
    ).toBeVisible();
});
