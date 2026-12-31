import { render, screen, waitFor } from "@testing-library/react";
import userEvent, { type UserEvent } from "@testing-library/user-event";
import { usePathname } from "next/navigation";
import { beforeEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { fakeBackend } from "@/test/fake-backend";
import { fillIn } from "@/test/fill-in";
import { ReportButton } from "./report-button";

vi.mock("next/navigation", () => ({ usePathname: vi.fn() }));

beforeEach(() => {
    vi.mocked(usePathname).mockReturnValue("/s/raj/my-trip");
});

async function openForm(user: UserEvent) {
    await user.click(screen.getByRole("button", { name: "Report this link" }));

    return screen.findByRole("dialog", { name: "Report this link" });
}

async function start() {
    render(<ReportButton />, { wrapper: QueryProvider });

    const user = userEvent.setup();
    await openForm(user);

    return user;
}

const choose = (user: UserEvent, reason: string) =>
    user.click(screen.getByRole("radio", { name: reason }));

const send = (user: UserEvent) =>
    user.click(screen.getByRole("button", { name: "Send report" }));

const isClosed = () =>
    waitFor(() => expect(screen.queryByRole("dialog")).toBeNull());

test("reports the link of this page, and says that it arrived", async () => {
    const requests = fakeBackend({ status: 201 });
    const user = await start();

    // The visitor sees it already, so there is nothing to paste.
    expect(screen.queryByLabelText("Link")).toBeNull();
    // The visitor knows what we save before sending.
    expect(screen.getByText(/We save which link it is/)).toHaveTextContent(
        /but not who you are.*never learns who reported it.*after one year/,
    );

    await choose(user, "Phishing");
    await fillIn(user, "Details (optional)", "  It asks for my password.  ");
    await fillIn(user, "Your email (optional)", " ravi@example.com ");
    await send(user);

    expect(
        await screen.findByRole("heading", { name: "Your report has arrived" }),
    ).toHaveFocus();
    expect(requests).toEqual([
        {
            path: "/content-reports",
            body: {
                link: "/s/raj/my-trip",
                reason: "PHISHING",
                details: "It asks for my password.",
                email: "ravi@example.com",
            },
        },
    ]);

    await user.click(screen.getByRole("button", { name: "Done" }));
    await isClosed();
});

test("needs a reason, and starts without one", async () => {
    const requests = fakeBackend();
    const user = await start();

    await send(user);

    expect(await screen.findByText("Choose what is wrong.")).toBeVisible();
    // The button is far below on a phone, so the page must move to the problem.
    expect(screen.getByRole("radio", { name: "Spam" })).toHaveFocus();
    screen
        .getAllByRole("radio")
        .forEach((reason) => expect(reason).not.toBeChecked());
    expect(requests).toEqual([]);
});

test('"Something else" needs details', async () => {
    const requests = fakeBackend({ status: 201 });
    const user = await start();

    await choose(user, "Something else");
    await send(user);

    expect(await screen.findByText("Write what is wrong.")).toBeVisible();
    expect(screen.getByLabelText("Details")).toHaveFocus();
    expect(requests).toEqual([]);

    await fillIn(user, "Details", "This is a photo of me.");
    await send(user);

    expect(await screen.findByText("Your report has arrived")).toBeVisible();
});

test.each([
    [
        "Details (optional)",
        "a".repeat(2001),
        "Use at most 2,000 characters. You have 2,001.",
    ],
    [
        "Your email (optional)",
        "ravi",
        "Enter the full email address, such as raj@example.com.",
    ],
])("checks the field %s", async (label, text, problem) => {
    const requests = fakeBackend();
    const user = await start();

    await choose(user, "Spam");
    await fillIn(user, label, text);
    await send(user);

    expect(await screen.findByText(problem)).toBeVisible();
    expect(requests).toEqual([]);
});

test("keeps the answers when the visitor closes the form", async () => {
    const user = await start();
    await choose(user, "Harmful");
    await fillIn(user, "Details (optional)", "It is a virus.");
    await user.keyboard("{Escape}");
    await isClosed();

    await openForm(user);

    expect(screen.getByRole("radio", { name: "Harmful" })).toBeChecked();
    expect(screen.getByLabelText("Details (optional)")).toHaveValue(
        "It is a virus.",
    );
});

test("says when VeryPlace already stopped the link", async () => {
    fakeBackend({
        status: 410,
        body: { code: "SHARED_ITEM_BLOCKED", detail: "It may be harmful." },
    });
    const user = await start();

    await choose(user, "Spam");
    await send(user);

    expect(
        await screen.findByRole("heading", {
            name: "This link is already turned off",
        }),
    ).toHaveFocus();
});

test("shows why it did not work, and keeps the answers", async () => {
    fakeBackend("no connection");
    const user = await start();

    await choose(user, "Spam");
    await fillIn(user, "Details (optional)", "Many ads.");
    await send(user);

    expect(await screen.findByRole("alert")).toHaveTextContent(/connection/);
    expect(screen.getByLabelText("Details (optional)")).toHaveValue(
        "Many ads.",
    );
});

test("stays open while it sends the report", async () => {
    const requests = fakeBackend("no answer yet");
    const user = await start();

    await choose(user, "Spam");
    await send(user);
    await send(user);
    await user.keyboard("{Escape}");

    expect(screen.getByRole("dialog")).toBeVisible();
    expect(screen.queryByRole("button", { name: "Close" })).toBeNull();
    expect(requests).toHaveLength(1);
});
