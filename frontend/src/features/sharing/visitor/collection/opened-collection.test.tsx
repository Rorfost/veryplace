import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { startDownload } from "@/lib/start-download";
import { answerWithoutAccess } from "@/test/no-access";
import type { PublicCollection } from "@/features/community/queries";
import { SharedItemScreen } from "../shared-item-screen";
import type { SharedCollection, SharedThing } from "./queries";

const item = {
    kind: "COLLECTION",
    needsPassword: false,
    hasOpenLimit: false,
    collects: false,
    website: null,
    targetUrl: null,
    opensAt: null,
    file: null,
    preview: null,
} as const;

const thingOf = (
    kind: SharedThing["kind"],
    id: string,
    details: Partial<SharedThing>,
): SharedThing => ({
    placeId: `place-${id}`,
    sectionId: null,
    kind,
    id,
    name: null,
    text: null,
    url: null,
    file: null,
    task: null,
    newsAt: "2027-01-02T10:00:00Z",
    ...details,
});

type Request = { method: string; path: string; key: string; body: unknown };

let collection: SharedCollection;
let requests: Request[];
/** In place of the collection, such as a link that its owner turned off. */
let problem: string | undefined;

vi.mock("@/lib/start-download");

/** A small backend for one shared collection. */
beforeEach(() => {
    requests = [];
    problem = undefined;
    vi.mocked(startDownload).mockReset();
    document.cookie = "XSRF-TOKEN=token; path=/";
    collection = {
        name: "Trip to Goa",
        description: "Our week at the sea",
        changedAt: "2027-01-03T10:00:00Z",
        owner: null,
        hasSteps: false,
        canEdit: false,
        canSaveCopy: true,
        look: "LIST",
        cover: null,
        picturesAddress: "/api/v1/shared-pictures/p1/",
        isFollowing: false,
        sections: [{ id: "d1", title: "Day 1" }],
        things: [
            thingOf("NOTE", "n1", { name: "Plan", text: "Beach first" }),
            thingOf("TASK", "t1", {
                name: "Pack",
                text: "Take a hat",
                task: { isDone: true, dueDate: null, dueTime: null },
            }),
            thingOf("FILE", "f1", {
                name: "Ticket.pdf",
                sectionId: "d1",
                file: { contentType: "application/pdf", sizeBytes: 2048 },
            }),
            thingOf("LINK", "l1", {
                sectionId: "d1",
                url: "https://veryplace.example/s/k7m2xq9r",
            }),
        ],
        tickedPlaceIds: null,
    };

    vi.stubGlobal(
        "fetch",
        vi.fn(async (address: string, options: RequestInit) => {
            const path = address.replace("/api/v1", "");
            const method = options.method ?? "GET";
            const withoutAccess = answerWithoutAccess(path);

            if (withoutAccess) {
                return withoutAccess;
            }

            requests.push({
                method,
                path,
                key: new Headers(options.headers).get("X-Visit-Key") ?? "",
                body: options.body ? JSON.parse(String(options.body)) : null,
            });

            return answer(method, path);
        }),
    );
});

afterEach(() => {
    publicCollection = null;
    sessionStorage.clear();
    localStorage.clear();
    window.history.replaceState(null, "", "/");
});

/** Only for a collection that its owner put on the page "Discover". */
let publicCollection: PublicCollection | null = null;

function answer(method: string, path: string) {
    if (path.endsWith("/opens")) {
        problem = undefined;

        return Response.json({
            targetUrl: null,
            text: null,
            note: null,
            file: null,
            encryptedText: null,
            collection: { visitKey: `key-${requests.length}` },
        });
    }

    if (problem) {
        return Response.json(
            { code: problem, detail: "Not now." },
            { status: 410 },
        );
    }

    if (path === "/shared-collection/community") {
        return Response.json({
            collection: publicCollection,
            isAuthorFollowed: false,
        });
    }

    if (path.includes("/notes/")) {
        return Response.json({
            title: "Plan",
            content: {
                type: "doc",
                content: [
                    {
                        type: "paragraph",
                        content: [{ type: "text", text: "Swim at seven" }],
                    },
                ],
            },
            changedAt: "2027-01-03T10:00:00Z",
        });
    }

    if (path.endsWith("/downloads")) {
        return Response.json({ downloadUrl: "/api/v1/downloads/abc" });
    }

    return method === "PUT"
        ? new Response(null, { status: 204 })
        : Response.json(collection);
}

function openLink(changes = {}) {
    return render(
        <SharedItemScreen
            link={{ code: "g0a12345" }}
            item={{ ...item, ...changes }}
        />,
        { wrapper: QueryProvider },
    );
}

const title = () =>
    screen.findByRole("heading", { level: 1, name: "Trip to Goa" });

const opens = () => requests.filter(({ path }) => path.endsWith("/opens"));

test("opens at once and shows every kind of thing", async () => {
    openLink();

    expect(await title()).toHaveFocus();
    expect(screen.getByText("Our week at the sea")).toBeVisible();
    expect(screen.getByText("Take a hat")).toBeVisible();
    expect(screen.getByText("Done")).toBeVisible();
    expect(screen.queryByText(/^Shared by/)).toBeNull();

    // Without its password, not even the name of a link is known.
    const link = screen.getByRole("link", { name: /^Protected link/ });
    expect(link).toHaveAttribute(
        "href",
        "https://veryplace.example/s/k7m2xq9r",
    );
    expect(link).toHaveAttribute("target", "_blank");
    expect(requests).toContainEqual(
        expect.objectContaining({ path: "/shared-collection", key: "key-1" }),
    );
});

test("a note opens on the page, and a file downloads", async () => {
    const user = userEvent.setup();
    openLink();
    await title();

    await user.click(screen.getByRole("button", { name: "Plan" }));
    expect(await screen.findByText("Swim at seven")).toBeVisible();
    await user.click(screen.getByRole("button", { name: "Plan" }));
    expect(screen.queryByText("Swim at seven")).toBeNull();

    await user.click(
        screen.getByRole("button", { name: "Download Ticket.pdf" }),
    );
    await waitFor(() =>
        expect(startDownload).toHaveBeenCalledWith("/api/v1/downloads/abc"),
    );
});

test("says who shares it only when the owner wants it", async () => {
    collection.owner = { name: "Raj Patel", username: "raj" };
    openLink();
    await title();

    expect(screen.getByText("Shared by Raj Patel (@raj)")).toBeVisible();
});

test("a reload is not one more open", async () => {
    const { unmount } = openLink();
    await title();
    unmount();

    openLink({ needsPassword: true });

    expect(await title()).toBeVisible();
    expect(opens()).toHaveLength(1);
});

test("after a long time, one click opens it again", async () => {
    const user = userEvent.setup();
    const { unmount } = openLink();
    await title();
    unmount();

    problem = "VISIT_ENDED";
    openLink();
    await user.click(
        await screen.findByRole("button", { name: "Open collection" }),
    );

    expect(await title()).toBeVisible();
    expect(opens()).toHaveLength(2);
});

test("closes when the owner turns off the link", async () => {
    const { unmount } = openLink();
    await title();
    unmount();

    problem = "SHARED_ITEM_TURNED_OFF";
    openLink();

    expect(
        await screen.findByRole("heading", { name: "This link is turned off" }),
    ).toBeVisible();
    expect(screen.queryByText("Our week at the sea")).toBeNull();
});

test("asks for the password first", async () => {
    openLink({ needsPassword: true });

    expect(
        await screen.findByRole("heading", {
            name: "This collection needs a password",
        }),
    ).toBeVisible();
    expect(requests).toEqual([]);
});

// Steps

const step = (name: string) => screen.findByRole("checkbox", { name });

test("without a login, the browser remembers the ticks", async () => {
    collection.hasSteps = true;
    const user = userEvent.setup();
    const { unmount } = openLink();

    await user.click(await step("Step 2: Pack"));
    expect(screen.getByText("1 of 4 steps ticked")).toBeVisible();
    expect(requests.some(({ method }) => method === "PUT")).toBe(false);
    unmount();

    openLink();
    expect(await step("Step 2: Pack")).toBeChecked();
});

test("a login takes over the ticks of this browser", async () => {
    collection.hasSteps = true;
    const user = userEvent.setup();
    const { unmount } = openLink();
    await user.click(await step("Step 2: Pack"));
    unmount();

    collection.tickedPlaceIds = [];
    openLink();

    expect(await step("Step 2: Pack")).toBeChecked();
    await waitFor(() =>
        expect(requests.at(-1)).toMatchObject({
            method: "PUT",
            path: "/shared-collection/ticks",
            body: { placeIds: ["place-t1"], isTicked: true },
        }),
    );
    await waitFor(() =>
        expect(Object.keys(localStorage)).toEqual(["veryplace-visits"]),
    );
    expect(screen.queryByRole("link", { name: /Make your own/ })).toBeNull();
});

test("a link can lead to one section", async () => {
    const scrolledTo: string[] = [];
    Element.prototype.scrollIntoView = function () {
        scrolledTo.push(this.id);
    };
    window.history.replaceState(null, "", "/s/g0a12345#d1");

    openLink();
    await title();

    expect(scrolledTo).toEqual(["d1"]);
    const list = within(screen.getByRole("list"));
    await userEvent.click(list.getByRole("button", { name: "Day 1" }));
    expect(list.queryByText("Ticket.pdf")).toBeNull();
});

test("saves everything or one thing, only when the owner allows it", async () => {
    const save = /to my VeryPlace$/;
    const page = openLink();
    await title();

    // The protected link has no copy.
    expect(
        screen
            .getAllByRole("button", { name: save })
            .map((button) => button.getAttribute("aria-label") ?? "all"),
    ).toEqual([
        "all",
        "Save Plan to my VeryPlace",
        "Save Pack to my VeryPlace",
        "Save Ticket.pdf to my VeryPlace",
    ]);

    page.unmount();
    collection.canSaveCopy = false;
    openLink();
    await title();

    expect(screen.queryByRole("button", { name: save })).toBeNull();
});

test("marks what is new since the last visit, only in this browser", async () => {
    const visit = {
        id: "g0a12345",
        seenBefore: null,
        seen: Date.parse("2027-01-02T12:00:00Z"),
        openAt: Date.now() - 24 * 60 * 60 * 1000,
    };
    localStorage.setItem("veryplace-visits", JSON.stringify([visit]));
    collection.things[0].newsAt = "2027-01-03T10:00:00Z";

    openLink();
    await title();

    expect(screen.getByText(/^1 thing is new or changed/)).toBeVisible();
    expect(screen.getAllByText("New")).toHaveLength(1);
});

test("a login comes only when a visitor wants to follow", async () => {
    const user = userEvent.setup();
    const { unmount } = openLink();
    await title();

    await user.click(screen.getByRole("button", { name: "Get updates" }));
    expect(
        await screen.findByRole("dialog", {
            name: "Log in to get updates",
        }),
    ).toBeVisible();
    expect(requests.some(({ path }) => path.endsWith("/follow"))).toBe(false);
    unmount();

    // With a login, one click is enough.
    collection.tickedPlaceIds = [];
    openLink();
    await user.click(
        await screen.findByRole("button", { name: "Get updates" }),
    );
    await waitFor(() =>
        expect(requests).toContainEqual(
            expect.objectContaining({
                method: "PUT",
                path: "/shared-collection/follow",
            }),
        ),
    );
});

test("prints the chosen sections with complete notes, in the same visit", async () => {
    const print = vi.fn();
    vi.stubGlobal("print", print);
    // The test browser loads no pictures.
    HTMLImageElement.prototype.decode = async () => {};
    const user = userEvent.setup();
    openLink();
    await title();

    await user.click(screen.getByRole("button", { name: "Print" }));
    const paper = await screen.findByRole("article", { name: "Preview" });
    expect(await within(paper).findByText("Swim at seven")).toBeVisible();
    expect(within(paper).getByText("Protected link")).toBeVisible();

    await user.click(screen.getByRole("checkbox", { name: "Day 1" }));
    expect(within(paper).queryByText("Ticket.pdf")).toBeNull();

    await user.click(
        screen.getByRole("button", { name: "Print or save as PDF" }),
    );
    await waitFor(() => expect(print).toHaveBeenCalledOnce());
    expect(opens()).toHaveLength(1);
});

test("a public collection shows who made it, and a visitor can follow them", async () => {
    publicCollection = {
        id: "c1",
        name: "Trip to Goa",
        description: null,
        coverPattern: null,
        coverUrl: null,
        things: 3,
        path: "/s/g0a12345",
        publishedAt: "2027-01-03T10:00:00Z",
        author: { username: "mia", name: "Mia", photoUrl: null },
        thanks: 5,
        saves: 2,
        isThanked: false,
        isMine: false,
    };
    const user = userEvent.setup();
    openLink();

    expect(await screen.findByRole("link", { name: "Mia" })).toHaveAttribute(
        "href",
        "/u/mia",
    );
    expect(
        screen.getByRole("button", { name: /^Thank you for .*, 5$/ }),
    ).toBeVisible();

    await user.click(screen.getByRole("button", { name: "Follow Mia" }));
    expect(
        await screen.findByRole("dialog", { name: "Log in to follow Mia" }),
    ).toBeVisible();
});
