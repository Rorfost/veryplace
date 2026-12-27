import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { fakeBackend } from "@/test/fake-backend";
import { FeedbackScreen } from "./feedback-screen";
import { MessageScreen } from "./message-screen";
import type { FeedbackMessage, MessageDetails } from "./queries";

vi.mock("next/navigation", () => ({
    usePathname: () => "/admin/reports/feedback",
}));

const someMessage: FeedbackMessage = {
    id: "message-1",
    status: "NEW",
    kind: "PROBLEM",
    message: "The QR code is too small.",
    page: "/links",
    browser: "Chrome",
    system: "Windows",
    windowWidth: 1280,
    windowHeight: 720,
    hasScreenshot: true,
    sentAt: new Date().toISOString(),
};

const answer = (body: unknown, status = 200) => ({ status, body });

const page = (...items: FeedbackMessage[]) =>
    answer({ items, nextCursor: null });

const details = (
    changes: Partial<FeedbackMessage> = {},
    sender: MessageDetails["sender"] = {
        username: "asha",
        email: "asha@example.com",
    },
) => answer({ message: { ...someMessage, ...changes }, sender });

async function openMessage() {
    render(<MessageScreen feedbackId="message-1" />, {
        wrapper: QueryProvider,
    });
    await screen.findByRole("heading", { level: 1 });

    return userEvent.setup();
}

const fact = (name: string) =>
    screen.getByText(name, { selector: "dt" }).nextElementSibling;

const choice = (name: string) => screen.getByRole("radio", { name });

test("lists the messages, and filters them by status and kind", async () => {
    const requests = fakeBackend(page(someMessage), page(), page());
    render(<FeedbackScreen />, { wrapper: QueryProvider });
    const user = userEvent.setup();

    expect(
        await screen.findByRole("link", { name: someMessage.message }),
    ).toHaveAttribute("href", "/admin/reports/feedback/message-1");
    expect(screen.getByText("/links with Chrome on Windows")).toBeVisible();
    expect(screen.getByText("Problem")).toBeVisible();

    await user.click(choice("Ideas"));
    expect(
        await screen.findByText("No message fits these filters."),
    ).toBeVisible();
    await user.click(choice("Resolved"));

    await waitFor(() =>
        expect(requests.map(({ path }) => path)).toEqual([
            "/admin/feedback?status=NEW",
            "/admin/feedback?status=NEW&kind=IDEA",
            "/admin/feedback?status=RESOLVED&kind=IDEA",
        ]),
    );
});

test("shows a message with everything that helps to answer it", async () => {
    fakeBackend(details());
    await openMessage();

    expect(screen.getByRole("heading", { name: "Problem" })).toBeVisible();
    expect(screen.getByText(someMessage.message)).toBeVisible();
    expect(fact("From")).toHaveTextContent("asha");
    expect(
        screen.getByRole("link", { name: "asha@example.com" }),
    ).toHaveAttribute(
        "href",
        "mailto:asha@example.com?subject=Your%20message%20to%20VeryPlace",
    );
    expect(fact("Page")).toHaveTextContent("/links");
    expect(fact("Device")).toHaveTextContent("Chrome on Windows");
    expect(fact("Window")).toHaveTextContent("1280 × 720 pixels");

    const picture = screen.getByRole("img", { name: /picture of the user/ });
    const address = "/api/v1/admin/feedback/message-1/screenshot";
    expect(picture).toHaveAttribute("src", address);
    expect(picture.closest("a")).toHaveAttribute("href", address);

    fireEvent.error(picture);
    expect(screen.getByText(/We could not load the picture/)).toBeVisible();
});

test("a message can have less", async () => {
    fakeBackend(
        details(
            {
                page: null,
                browser: null,
                system: null,
                windowWidth: null,
                windowHeight: null,
                hasScreenshot: false,
            },
            null,
        ),
    );
    await openMessage();

    expect(fact("From")).toHaveTextContent("A deleted account");
    expect(screen.queryByText("Email")).toBeNull();
    expect(fact("Page")).toHaveTextContent("Unknown");
    expect(screen.queryByText("Window")).toBeNull();
    expect(screen.queryByRole("img")).toBeNull();
});

test("a new status is saved at once", async () => {
    const requests = fakeBackend(details(), details({ status: "RESOLVED" }));
    const user = await openMessage();
    expect(choice("New")).toBeChecked();

    await user.click(choice("Resolved"));

    expect(choice("Resolved")).toBeChecked();
    await waitFor(() =>
        expect(requests[1]).toEqual({
            path: "/admin/feedback/message-1",
            body: { status: "RESOLVED" },
        }),
    );
    expect(choice("Resolved")).toBeChecked();
    expect(choice("Resolved")).toHaveFocus();
});

test("when a new status is not saved, the old one comes back", async () => {
    fakeBackend(details(), "no connection");
    const user = await openMessage();

    await user.click(choice("Resolved"));

    expect(await screen.findByRole("alert")).toBeVisible();
    expect(choice("New")).toBeChecked();
});
