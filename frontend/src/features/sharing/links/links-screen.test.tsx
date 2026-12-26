import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { LoginWatcher } from "@/features/account/session/login-watcher";
import { asha } from "@/test/asha";
import { fakeBackend } from "@/test/fake-backend";
import { fillIn } from "@/test/fill-in";
import { someLink } from "@/test/some-link";
import { LinksScreen } from "./links-screen";
import type { Link } from "./queries";

let nextId = 1;

const link = (changes: Partial<Link> = {}): Link => ({
    ...someLink,
    id: `id-${nextId++}`,
    ...changes,
});

const page = (items: Link[], nextCursor: string | null = null) => ({
    status: 200,
    body: { items, nextCursor },
});

function openLinks() {
    render(
        <LoginWatcher account={asha}>
            <LinksScreen />
        </LoginWatcher>,
        { wrapper: QueryProvider },
    );

    return userEvent.setup();
}

const rows = async () => {
    const list = await screen.findByRole("region", { name: "Your links" });

    return within(list).findAllByRole("listitem");
};

test("each row says where the link goes and how it is", async () => {
    fakeBackend(
        page([
            link({
                id: "1",
                shortUrl: "https://veryplace.example/s/asha/goa",
                openCount: 3,
                maxOpens: 10,
                createdAt: new Date().toISOString(),
            }),
            link({ status: "TURNED_OFF", openCount: 1 }),
            link({ status: "EXPIRED", openCount: 1200 }),
            link({ status: "USED_UP", openCount: 5, maxOpens: 5 }),
            link({ status: "BLOCKED", blockReason: "SPAM" }),
        ]),
    );
    openLinks();

    const [first, off, expired, usedUp, blocked] = await rows();

    expect(
        within(first).getByRole("link", {
            name: "veryplace.example/s/asha/goa",
        }),
    ).toHaveAttribute("href", "/links/1");
    expect(first).toHaveTextContent("goa-hotels.example/rooms");
    expect(first).toHaveTextContent("3 of 10 opens");
    expect(first).toHaveTextContent("Created today");
    expect(off).toHaveTextContent("1 openTurned off");
    expect(expired).toHaveTextContent("1,200 opensExpired");
    expect(usedUp).toHaveTextContent("Used up");
    expect(blocked).toHaveTextContent("Blocked by VeryPlace");
    expect(within(blocked).queryByRole("button")).toBeNull();
});

test("copies a link from its row", async () => {
    fakeBackend(page([link()]));
    const user = openLinks();
    const [row] = await rows();

    await user.click(within(row).getByRole("button", { name: /^Copy link/ }));

    expect(await navigator.clipboard.readText()).toBe(someLink.shortUrl);
});

test("without links, there is no search", async () => {
    fakeBackend(page([]));
    openLinks();

    expect(
        await screen.findByText(/Your short links will stand here/),
    ).toBeVisible();
    expect(screen.queryByRole("searchbox")).toBeNull();
});

test("searches after the user stops typing, and can show everything again", async () => {
    const requests = fakeBackend(
        page([link(), link()]),
        page([]),
        page([link()]),
    );
    const user = openLinks();
    await rows();

    await user.type(screen.getByRole("searchbox"), " goa &");

    expect(await screen.findByText("No link fits your search.")).toBeVisible();
    expect(requests.map(({ path }) => path)).toEqual([
        "/links?",
        "/links?search=goa+%26",
    ]);

    await user.click(screen.getByRole("button", { name: "Show all links" }));

    // The first answer is still in memory, so the rows are here at once.
    expect(await rows()).toHaveLength(2);
    expect(screen.getByRole("searchbox")).toHaveValue("");
});

test("shows only the links that work, or only the others", async () => {
    const requests = fakeBackend(
        page([link(), link()]),
        page([link()]),
        page([link({ status: "EXPIRED" })]),
    );
    const user = openLinks();
    await rows();

    await user.click(screen.getByRole("radio", { name: "Working" }));
    await waitFor(async () => expect(await rows()).toHaveLength(1));

    await user.click(screen.getByRole("radio", { name: "Stopped" }));
    await waitFor(async () =>
        expect((await rows())[0]).toHaveTextContent("Expired"),
    );

    expect(requests.slice(1).map(({ path }) => path)).toEqual([
        "/links?working=true",
        "/links?working=false",
    ]);
});

test("loads older links", async () => {
    const requests = fakeBackend(
        page([link()], "next"),
        { status: 400, body: { code: "BAD_REQUEST", detail: "No." } },
        page([link()]),
    );
    const user = openLinks();
    await rows();

    await user.click(screen.getByRole("button", { name: "Show older" }));
    expect(
        await screen.findByText("We could not load the older links"),
    ).toBeVisible();

    await user.click(screen.getByRole("button", { name: "Try again" }));

    await waitFor(() =>
        expect(screen.getByText("That is everything.")).toHaveFocus(),
    );
    expect(await rows()).toHaveLength(2);
    expect(requests[2].path).toBe("/links?cursor=next");
});

test("says when the links do not load", async () => {
    fakeBackend(
        { status: 400, body: { code: "BAD_REQUEST", detail: "No." } },
        page([link()]),
    );
    const user = openLinks();

    expect(
        await screen.findByText("We could not load your links"),
    ).toBeVisible();

    await user.click(screen.getByRole("button", { name: "Try again" }));
    expect(await rows()).toHaveLength(1);
});

test("a new link is in the list at once", async () => {
    fakeBackend(page([]), { status: 201, body: someLink }, page([someLink]));
    const user = openLinks();
    await screen.findByText(/Your short links will stand here/);

    await fillIn(user, "Long address", "goa-hotels.example/rooms");
    await user.click(screen.getByRole("button", { name: "Create short link" }));

    expect(await rows()).toHaveLength(1);
});
