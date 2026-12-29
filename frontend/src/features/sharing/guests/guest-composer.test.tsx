import {
    act,
    fireEvent,
    render,
    screen,
    waitFor,
} from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { fakeBackend } from "@/test/fake-backend";
import { someGuestItem } from "@/test/some-guest-item";
import { GuestComposer } from "./guest-composer";

const { id, key, shortUrl, expiresAt } = someGuestItem;
const answer = { status: 201, body: { id, key, shortUrl, expiresAt } };

function openComposer(props = {}) {
    render(<GuestComposer label="What?" {...props} />, {
        wrapper: QueryProvider,
    });

    return userEvent.setup();
}

const field = () => screen.getByLabelText("What?");
const shareButton = () => screen.getByRole("button", { name: "Share" });
const choice = (name: string) => screen.getByRole("radio", { name });
const savedItems = () =>
    JSON.parse(localStorage.getItem("veryplace-guest-items") ?? "[]");

test("makes a short link from an address with Enter, and remembers it", async () => {
    const requests = fakeBackend(answer);
    const user = openComposer();

    // Nothing to choose as long as there is nothing to share.
    expect(screen.queryByRole("radio")).toBeNull();

    await user.type(field(), "https://goa-hotels.example/rooms{Enter}");

    expect(await screen.findByText("Your short link is ready")).toBeVisible();
    expect(screen.getByRole("button", { name: "Copy link" })).toHaveFocus();
    expect(screen.getByText("goa-hotels.example/rooms")).toBeVisible();
    expect(screen.getByText(/works until 23 January 2099/)).toBeVisible();
    expect(screen.getByText(/A free account gives it a name/)).toBeVisible();
    expect(
        screen.getByRole("link", { name: "Keep it with an account" }),
    ).toHaveAttribute("href", "/signup");
    expect(requests).toEqual([
        {
            path: "/guest-links",
            body: { targetUrl: "https://goa-hotels.example/rooms" },
        },
    ]);
    expect(savedItems()).toEqual([someGuestItem]);
});

test("shares a text, where Enter starts a new line", async () => {
    const requests = fakeBackend(answer);
    const user = openComposer();

    await user.type(field(), "Wifi{Enter}Goa-Beach");
    expect(field()).toHaveValue("Wifi\nGoa-Beach");
    expect(choice("Text")).toBeChecked();

    await user.type(screen.getByLabelText("Own name, if you like"), "Our Wifi");
    await user.type(field(), "{Control>}{Enter}{/Control}");

    expect(await screen.findByText("Your text is ready")).toBeVisible();
    expect(requests).toEqual([
        {
            path: "/guest-texts",
            body: {
                content: "Wifi\nGoa-Beach",
                format: "PLAIN",
                name: "our-wifi",
            },
        },
    ]);
    expect(savedItems()[0]).toMatchObject({ kind: "text", label: "Wifi" });
});

test("the visitor can say that an address is a text, until the field is empty again", async () => {
    const requests = fakeBackend(answer);
    const onKindChange = vi.fn();
    const user = openComposer({ onKindChange });

    await user.type(field(), "example.com");
    expect(choice("Short link")).toBeChecked();
    expect(onKindChange).toHaveBeenLastCalledWith("LINK");

    await user.click(choice("Code"));
    expect(onKindChange).toHaveBeenLastCalledWith("CODE");

    await user.clear(field());
    expect(onKindChange).toHaveBeenLastCalledWith(null);

    await user.type(field(), "example.com");
    expect(choice("Short link")).toBeChecked();

    await user.click(choice("Code"));
    await user.click(shareButton());

    await screen.findByText("Your text is ready");
    expect(requests[0].body).toEqual({
        content: "example.com",
        format: "CODE",
    });
});

test("an empty field needs something first", async () => {
    const requests = fakeBackend();
    const user = openComposer();

    await user.click(shareButton());

    expect(
        await screen.findByText("Paste a link or write a text."),
    ).toBeVisible();
    expect(requests).toEqual([]);
});

test.each([
    ["GUEST_NAME_TAKEN", 409, "Own name, if you like"],
    ["INVALID_LINK_TARGET", 400, "What?"],
    ["LINK_TARGET_DANGEROUS", 400, "What?"],
])("shows %s next to its field", async (code, status, label) => {
    fakeBackend({ status, body: { code, detail: "This does not work." } });
    const user = openComposer();

    await user.type(field(), "example.com");
    await user.type(screen.getByLabelText("Own name, if you like"), "my-trip");
    await user.click(shareButton());

    expect(await screen.findByText("This does not work.")).toBeVisible();
    expect(screen.getByLabelText(label)).toHaveFocus();
    expect(screen.getByLabelText(label)).toBeInvalid();
});

test.each([
    ["GUEST_LIMIT", 429],
    ["GUEST_SHARING_OFF", 403],
])("offers an account after %s, and keeps the text", async (code, status) => {
    fakeBackend({ status, body: { code, detail: "You need an account." } });
    const user = openComposer();

    await user.type(field(), "hello");
    await user.click(shareButton());

    expect(await screen.findByText("You need an account.")).toBeVisible();
    expect(
        screen.getByRole("link", { name: "Create a free account" }),
    ).toHaveAttribute("href", "/signup");
    expect(field()).toHaveValue("hello");
    expect(savedItems()).toEqual([]);
});

test("the next thing starts with an empty field, and the list has a link", async () => {
    fakeBackend(answer);
    const user = openComposer({ linksToList: true });
    const listLink = () =>
        screen.queryByRole("link", { name: "See what you shared here" });

    expect(listLink()).toBeNull();

    await user.type(field(), "example.com{Enter}");
    await user.click(
        await screen.findByRole("button", { name: "Share something else" }),
    );

    expect(field()).toHaveValue("");
    expect(field()).toHaveFocus();
    expect(listLink()).toHaveAttribute("href", "/share");
});

test("Enter twice shares only one thing", async () => {
    const requests = fakeBackend("no answer yet", answer);
    const user = openComposer();

    await user.type(field(), "example.com{Enter}{Enter}");
    await user.type(field(), "{Enter}");

    expect(requests).toHaveLength(1);
});

test("two Enter keys in the same moment share only one thing", async () => {
    const requests = fakeBackend("no answer yet", answer);
    const user = openComposer();
    await user.type(field(), "example.com");

    // Without a wait, so the page cannot show yet that it is busy.
    act(() => {
        fireEvent.keyDown(field(), { key: "Enter" });
        fireEvent.keyDown(field(), { key: "Enter" });
    });

    await waitFor(() => expect(requests).toHaveLength(1));
    // The second one would come right after the first.
    await act(() => new Promise((resolve) => setTimeout(resolve, 50)));
    expect(requests).toHaveLength(1);
});

test("a problem with the address is gone when it is shared as a text", async () => {
    fakeBackend({
        status: 400,
        body: { code: "INVALID_LINK_TARGET", detail: "No website." },
    });
    const user = openComposer();

    await user.type(field(), "example.com{Enter}");
    expect(await screen.findByText("No website.")).toBeVisible();

    await user.click(choice("Text"));

    expect(screen.queryByText("No website.")).toBeNull();
});
