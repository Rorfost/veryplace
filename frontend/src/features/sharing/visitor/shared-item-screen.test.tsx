import { StrictMode } from "react";
import { cleanup, render, screen } from "@testing-library/react";
import userEvent, { type UserEvent } from "@testing-library/user-event";
import { usePathname } from "next/navigation";
import { beforeEach, expect, test, vi } from "vitest";
import { FreshVisit } from "@/components/fresh-visit";
import { QueryProvider } from "@/components/query-provider";
import { leaveTo } from "@/lib/fresh-page";
import { fakeBackend } from "@/test/fake-backend";
import { fillIn } from "@/test/fill-in";
import type { FoundItem } from "./find-shared-item";
import { SharedItemScreen } from "./shared-item-screen";

vi.mock("@/lib/fresh-page");
vi.mock("next/navigation", () => ({ usePathname: vi.fn() }));

beforeEach(() => {
    vi.mocked(leaveTo).mockReset();
    vi.mocked(usePathname).mockReturnValue("/s/k7m2xq9r");
});

const WEBSITE = "https://example.com/goa-trip?day=2";
const openedLink = { targetUrl: WEBSITE, text: null, encryptedText: null };
const withLimit = {
    kind: "LINK",
    needsPassword: false,
    hasOpenLimit: true,
    collects: false,
    website: null,
    targetUrl: null,
    opensAt: null,
    preview: null,
    file: null,
} as const;
const withPassword = {
    ...withLimit,
    needsPassword: true,
    hasOpenLimit: false,
} as const;

const simpleText = {
    ...withLimit,
    kind: "TEXT",
    hasOpenLimit: false,
} as const;
const tripPlan = {
    title: "Goa trip",
    content: "Day 1: beach\n\nDay 2: <b>fort</b>",
    format: "PLAIN",
};
const openedText = { targetUrl: null, text: tripPlan, encryptedText: null };

function openPage(item: FoundItem) {
    render(<SharedItemScreen link={{ code: "k7m2xq9r" }} item={item} />, {
        wrapper: QueryProvider,
    });

    return userEvent.setup();
}

const heading = (name: string) => screen.findByRole("heading", { name });
const pressOpen = (user: UserEvent, name = "Open link") =>
    user.click(screen.getByRole("button", { name }));

test("a link with a limit opens only after a click", async () => {
    const requests = fakeBackend({ status: 200, body: openedLink });
    const user = openPage(withLimit);

    expect(await heading("This link is ready to open")).toBeVisible();
    expect(screen.getByText(/limited number of times/)).toBeVisible();
    expect(requests).toEqual([]);

    await pressOpen(user);

    // For a website that the browser saves as a file, this page stays open.
    expect(await heading("The website opens now")).toHaveFocus();
    expect(screen.getByRole("link", { name: "Open website" })).toHaveAttribute(
        "href",
        WEBSITE,
    );
    expect(leaveTo).toHaveBeenCalledExactlyOnceWith(WEBSITE);
    expect(requests).toEqual([
        { path: "/shared-items/k7m2xq9r/opens", body: {} },
    ]);
});

test("a link with a name asks for the same name", async () => {
    const requests = fakeBackend({ status: 200, body: openedLink });
    render(
        <SharedItemScreen
            link={{ username: "raj", name: "my-trip" }}
            item={withLimit}
        />,
        { wrapper: QueryProvider },
    );

    await pressOpen(userEvent.setup());

    expect(await heading("The website opens now")).toBeVisible();
    expect(requests[0].path).toBe("/shared-items/raj/my-trip/opens");
});

test("says where the visitor came from", async () => {
    vi.spyOn(document, "referrer", "get").mockReturnValue(
        "https://www.instagram.com/",
    );
    const requests = fakeBackend({ status: 200, body: openedLink });
    const user = openPage(withPassword);

    await fillIn(user, "Password", "goa 2026");
    await pressOpen(user);

    expect(await heading("The website opens now")).toBeVisible();
    expect(requests[0].body).toEqual({
        password: "goa 2026",
        referrer: "https://www.instagram.com/",
    });
});

test("the button does not open the link twice", async () => {
    const requests = fakeBackend("no answer yet");
    const user = openPage(withLimit);

    await pressOpen(user);
    await pressOpen(user);

    expect(requests).toHaveLength(1);
});

test("the right password opens the link", async () => {
    const requests = fakeBackend({ status: 200, body: openedLink });
    const user = openPage(withPassword);

    expect(await heading("This link needs a password")).toBeVisible();
    expect(screen.queryByText(/limited number of times/)).toBeNull();

    await fillIn(user, "Password", "goa 2026");
    await pressOpen(user);

    expect(await heading("The website opens now")).toBeVisible();
    expect(leaveTo).toHaveBeenCalledExactlyOnceWith(WEBSITE);
    expect(requests).toEqual([
        {
            path: "/shared-items/k7m2xq9r/opens",
            body: { password: "goa 2026" },
        },
    ]);
});

test("a password page also says that there is a limit", async () => {
    openPage({ ...withPassword, hasOpenLimit: true });

    expect(await heading("This link needs a password")).toBeVisible();
    expect(screen.getByText(/limited number of times/)).toBeVisible();
});

test("an empty password sends nothing", async () => {
    const requests = fakeBackend();
    const user = openPage(withPassword);

    await pressOpen(user);

    expect(await screen.findByText("Enter the password.")).toBeVisible();
    expect(screen.getByLabelText("Password")).toHaveFocus();
    expect(requests).toEqual([]);
});

test("after a wrong password, the visitor can try again", async () => {
    fakeBackend(
        {
            status: 400,
            body: {
                code: "WRONG_SHARE_PASSWORD",
                detail: "This password is not correct.",
            },
        },
        { status: 200, body: openedLink },
    );
    const user = openPage(withPassword);

    await fillIn(user, "Password", "goa 2025");
    await pressOpen(user);

    expect(
        await screen.findByText("This password is not correct."),
    ).toBeVisible();
    expect(screen.getByLabelText("Password")).toHaveFocus();
    expect(leaveTo).not.toHaveBeenCalled();

    await user.clear(screen.getByLabelText("Password"));
    await fillIn(user, "Password", "goa 2026");
    await pressOpen(user);

    expect(await heading("The website opens now")).toBeVisible();
});

test("too many wrong passwords say how long to wait", async () => {
    fakeBackend({
        status: 429,
        body: { code: "TOO_MANY_REQUESTS", detail: "Wait." },
        headers: { "Retry-After": "80" },
    });
    const user = openPage(withPassword);

    await fillIn(user, "Password", "goa 2025");
    await pressOpen(user);

    expect(await screen.findByRole("alert")).toHaveTextContent(
        "Too many tries. Try again in 2 minutes.",
    );
});

test("without internet, the visitor can press the button again", async () => {
    fakeBackend("no connection", {
        status: 200,
        body: openedLink,
    });
    const user = openPage(withLimit);

    await pressOpen(user);
    expect(await screen.findByRole("alert")).toHaveTextContent(
        /We could not reach VeryPlace/,
    );

    await pressOpen(user);
    expect(await heading("The website opens now")).toBeVisible();
});

test("asks for a password that the owner just added", async () => {
    fakeBackend(
        {
            status: 403,
            body: { code: "SHARE_PASSWORD_NEEDED", detail: "Needs one." },
        },
        "no answer yet",
    );
    const user = openPage(withLimit);

    await pressOpen(user);
    expect(await heading("This link needs a password")).toHaveFocus();

    await fillIn(user, "Password", "goa 2026");
    await pressOpen(user);

    // The form must stay while the answer is on its way.
    expect(screen.getByLabelText("Password")).toHaveValue("goa 2026");
});

test.each([
    ["SHARED_ITEM_TURNED_OFF", "This link is turned off"],
    ["SHARED_ITEM_BLOCKED", "VeryPlace turned off this link"],
    ["SHARED_ITEM_DANGEROUS", "This link may be dangerous"],
    ["SHARED_ITEM_EXPIRED", "This link has expired"],
    ["SHARED_ITEM_USED_UP", "This link is used up"],
    ["SHARED_ITEM_NOT_FOUND", "This link does not exist"],
] as const)("%s has its own message", async (code, title) => {
    openPage({ problem: code });

    expect(await heading(title)).toBeVisible();
    expect(
        screen.getByRole("link", { name: "Go to the home page" }),
    ).toHaveAttribute("href", "/");
    expect(screen.queryByRole("button", { name: "Open link" })).toBeNull();
});

test("only a warning of Google names Google", async () => {
    openPage({ problem: "SHARED_ITEM_DANGEROUS" });
    expect(
        await screen.findByRole("link", {
            name: "Advisory provided by Google",
        }),
    ).toBeVisible();

    cleanup();

    openPage({ problem: "SHARED_ITEM_BLOCKED" });
    expect(await heading("VeryPlace turned off this link")).toBeVisible();
    expect(screen.queryByText(/Google/)).toBeNull();
});

test("a link of a guest says where it goes, and opens only after a click", async () => {
    const requests = fakeBackend({ status: 200, body: openedLink });
    const user = openPage({
        ...withLimit,
        hasOpenLimit: false,
        website: "example.com",
    });

    expect(await heading("This link goes to example.com")).toBeVisible();
    expect(screen.getByText(/without an account made it/)).toBeVisible();
    expect(requests).toEqual([]);

    await pressOpen(user);

    expect(leaveTo).toHaveBeenCalledExactlyOnceWith(WEBSITE);
});

test("a link that closes while the page is open says why", async () => {
    fakeBackend({
        status: 410,
        body: { code: "SHARED_ITEM_USED_UP", detail: "Used up." },
    });
    const user = openPage(withLimit);

    await pressOpen(user);

    expect(await heading("This link is used up")).toHaveFocus();
    expect(screen.queryByRole("button", { name: "Open link" })).toBeNull();
});

test.each([
    ["TOO_MANY_REQUESTS", "Too many tries"],
    ["SERVER_UNAVAILABLE", "VeryPlace is not available"],
    ["INTERNAL_SERVER_ERROR", "VeryPlace is not available"],
] as const)(
    "after %s, the visitor can try again later",
    async (code, title) => {
        openPage({ problem: code });

        expect(await heading(title)).toBeVisible();
        expect(screen.getByRole("button", { name: "Try again" })).toBeVisible();
    },
);

test("a simple text opens by itself, and only once", async () => {
    const requests = fakeBackend({ status: 200, body: openedText });
    // As on the real page: FreshVisit starts it again too. StrictMode works only on the outside.
    render(
        <StrictMode>
            <QueryProvider>
                <FreshVisit>
                    <SharedItemScreen
                        link={{ code: "k7m2xq9r" }}
                        item={simpleText}
                    />
                </FreshVisit>
            </QueryProvider>
        </StrictMode>,
    );

    expect(screen.getByRole("status")).toHaveTextContent("Opening the text…");
    expect(await heading("Goa trip")).toHaveFocus();

    // It is only text, so our page must show the HTML in it and never use it.
    expect(
        screen.getByText(/Day 1: beach/, { normalizer: (text) => text }),
    ).toHaveTextContent(tripPlan.content, { normalizeWhitespace: false });

    expect(leaveTo).not.toHaveBeenCalled();
    expect(requests).toEqual([
        { path: "/shared-items/k7m2xq9r/opens", body: {} },
    ]);
});

test("code keeps its lines, and the keyboard can move it sideways", async () => {
    const content = "if (a < b) {\n    return a;\n}";
    fakeBackend({
        status: 200,
        body: {
            targetUrl: null,
            text: { title: null, content, format: "CODE" },
            encryptedText: null,
        },
    });
    openPage(simpleText);

    expect(await heading("Shared text")).toBeVisible();

    const code = screen.getByRole("region", { name: "Code" });
    expect(code.textContent).toBe(content);
    expect(code).toHaveAttribute("tabindex", "0");
});

test("a text with a limit opens only after a click", async () => {
    const requests = fakeBackend({ status: 200, body: openedText });
    const user = openPage({ ...simpleText, hasOpenLimit: true });

    expect(await heading("This text is ready to open")).toBeVisible();
    expect(requests).toEqual([]);

    await pressOpen(user, "Open text");

    expect(await heading("Goa trip")).toBeVisible();
});

test("the right password shows the text", async () => {
    const requests = fakeBackend({ status: 200, body: openedText });
    const user = openPage({ ...simpleText, needsPassword: true });

    expect(await heading("This text needs a password")).toBeVisible();

    await fillIn(user, "Password", "goa 2026");
    await pressOpen(user, "Open text");

    expect(await heading("Goa trip")).toBeVisible();
    expect(requests[0].body).toEqual({ password: "goa 2026" });
});

test("a text that did not open by itself has a button", async () => {
    fakeBackend("no connection", { status: 200, body: openedText });
    const user = openPage(simpleText);

    expect(await screen.findByRole("alert")).toHaveTextContent(
        /We could not reach VeryPlace/,
    );
    await pressOpen(user, "Open text");

    expect(await heading("Goa trip")).toBeVisible();
});

test("a simple text asks for a password that the owner just added", async () => {
    fakeBackend({
        status: 403,
        body: { code: "SHARE_PASSWORD_NEEDED", detail: "Needs one." },
    });
    openPage(simpleText);

    expect(await heading("This text needs a password")).toHaveFocus();
});

test("copies a text as it is", async () => {
    const content = "\tif (a) {\n\t}\n";
    fakeBackend({
        status: 200,
        body: { ...openedText, text: { title: null, content, format: "CODE" } },
    });
    const user = openPage(simpleText);

    await user.click(await screen.findByRole("button", { name: "Copy code" }));

    expect(await navigator.clipboard.readText()).toBe(content);
    expect(screen.getByText(/We did not write or check it/)).toBeVisible();
});

test("a visitor can report a link before and after it opens", async () => {
    const requests = fakeBackend(
        { status: 200, body: openedText },
        { status: 201 },
    );
    const user = openPage({ ...simpleText, hasOpenLimit: true });

    expect(
        screen.getByRole("button", { name: "Report this link" }),
    ).toBeVisible();

    await pressOpen(user, "Open text");
    await heading("Goa trip");
    await user.click(screen.getByRole("button", { name: "Report this link" }));
    await user.click(await screen.findByRole("radio", { name: "Harmful" }));
    await user.click(screen.getByRole("button", { name: "Send report" }));
    await user.click(await screen.findByRole("button", { name: "Done" }));

    // It could be the only open of this link, so the text must still be here.
    expect(await heading("Goa trip")).toBeVisible();
    expect(requests[1]).toMatchObject({
        path: "/content-reports",
        body: { link: "/s/k7m2xq9r", reason: "HARMFUL" },
    });
});

test.each(["SHARED_ITEM_BLOCKED", "SHARED_ITEM_NOT_FOUND"] as const)(
    "after %s, there is nothing to report",
    async (problem) => {
        openPage({ problem });

        expect(await screen.findByRole("heading")).toBeVisible();
        expect(
            screen.queryByRole("button", { name: "Report this link" }),
        ).toBeNull();
    },
);
