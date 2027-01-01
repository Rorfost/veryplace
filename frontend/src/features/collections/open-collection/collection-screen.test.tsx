import { cleanup, screen, waitFor, within } from "@testing-library/react";
import type { UserEvent } from "@testing-library/user-event";
import { beforeEach, expect, test, vi } from "vitest";
import { fromMia, mia } from "@/test/access-app";
import {
    backend,
    commentOf,
    installCollectionsApp,
    namesIn,
    openPage,
    thingOf,
} from "@/test/collections-app";
import { CollectionScreen } from "./collection-screen";

const replace = vi.fn();

vi.mock("next/navigation", async () => ({
    ...(await import("@/test/next-address")),
    useRouter: () => ({ replace }),
}));

beforeEach(() => void replace.mockReset());

installCollectionsApp();

const open = (collectionId = "goa") =>
    openPage(
        <CollectionScreen collectionId={collectionId} />,
        `/collections/${collectionId}`,
    );

const row = async (name: string) =>
    (await screen.findByRole("link", { name: new RegExp(`^${name}`) })).closest(
        "li",
    )!;

async function choose(user: UserEvent, button: string, action: string) {
    await user.click(await screen.findByRole("button", { name: button }));
    await user.click(await screen.findByRole("menuitem", { name: action }));
}

test("shows all kinds in one list, and every thing knows the way back", async () => {
    open();

    expect(await row("Plan")).toHaveTextContent("Day one");
    expect(await row("Ticket.pdf")).toHaveTextContent("2 KB");
    expect(screen.getByRole("link", { name: "Plan" })).toHaveAttribute(
        "href",
        "/notes/n1?collection=goa",
    );
    expect(screen.getByRole("link", { name: "Ticket.pdf" })).toHaveAttribute(
        "href",
        "/files/f1?collection=goa",
    );

    const website = screen.getByRole("link", { name: /^Trains/ });
    expect(website).toHaveAttribute("href", "https://trains.example/goa");
    expect(website).toHaveAttribute("target", "_blank");
    expect(screen.getByText("3 things")).toBeVisible();
});

test("says what to do first in an empty collection", async () => {
    open("home");

    expect(
        await screen.findByText(/^Nothing is in this collection yet/),
    ).toBeVisible();
    expect(screen.getByRole("button", { name: "Add" })).toBeVisible();
});

test("a collection that is not there leads to the list", async () => {
    open("other");

    expect(
        await screen.findByRole("heading", { name: /collection/i }),
    ).toBeVisible();
    expect(
        screen
            .getAllByRole("link")
            .every((link) => link.getAttribute("href") === "/collections"),
    ).toBe(true);
});

// Order

test("moves a thing with the menu", async () => {
    const user = open();

    await choose(user, "More for Trains", "Move up");

    await waitFor(() =>
        expect(namesIn("goa")).toEqual(["Plan", "Trains", "Ticket.pdf"]),
    );
    expect(screen.getByText("Moved below Plan")).toBeInTheDocument();
});

test("moves a thing with the arrow keys, also to the start", async () => {
    const user = open();
    const handle = await screen.findByRole("button", { name: /^Move Trains/ });

    handle.focus();
    await user.keyboard("{ArrowUp}{ArrowUp}{ArrowUp}");

    await waitFor(() =>
        expect(namesIn("goa")).toEqual(["Trains", "Plan", "Ticket.pdf"]),
    );
    expect(screen.getByRole("button", { name: /^Move Trains/ })).toHaveFocus();
});

test("shows the old order again when the change does not work", async () => {
    const user = open();
    await row("Plan");
    backend.isBroken = true;

    await choose(user, "More for Trains", "Move up");

    expect(
        await screen.findByText("Problem: INTERNAL_SERVER_ERROR"),
    ).toBeVisible();
    await waitFor(() =>
        expect(
            screen
                .getAllByRole("button", { name: /^More for/ })
                .map((button) => button.getAttribute("aria-label")),
        ).toEqual(["More for Plan", "More for Ticket.pdf", "More for Trains"]),
    );
});

// Take out and add

test("takes a thing out, and puts it back at its place", async () => {
    const user = open();

    await choose(user, "More for Ticket.pdf", "Take out of this collection");
    await waitFor(() => expect(namesIn("goa")).toEqual(["Plan", "Trains"]));

    await user.click(await screen.findByRole("button", { name: "Undo" }));
    await waitFor(() =>
        expect(namesIn("goa")).toEqual(["Plan", "Ticket.pdf", "Trains"]),
    );
});

test("makes a new task in the collection", async () => {
    const user = open("home");

    await choose(user, "Add", "New task");
    const dialog = within(await screen.findByRole("dialog"));
    await user.type(dialog.getAllByRole("textbox")[0], "Call Ravi{Enter}");

    await waitFor(() => expect(namesIn("home")).toEqual(["Call Ravi"]));
    expect(await row("Call Ravi")).toBeVisible();
    expect(screen.queryByRole("dialog")).toBeNull();
});

test("a new note and a new text know their collection", async () => {
    const user = open("home");
    await user.click(await screen.findByRole("button", { name: "Add" }));

    expect(
        await screen.findByRole("menuitem", { name: "New note" }),
    ).toHaveAttribute("href", "/notes/new?collection=home");
    expect(screen.getByRole("menuitem", { name: "New text" })).toHaveAttribute(
        "href",
        "/texts/new?collection=home",
    );
});

test("adds several things that the user already has", async () => {
    const user = open();

    await choose(user, "Add", "Something that I have");
    const dialog = within(await screen.findByRole("dialog"));

    // It is already in the collection.
    expect(
        await dialog.findByRole("checkbox", { name: /^Plan/ }),
    ).toHaveAttribute("aria-disabled", "true");

    await user.click(dialog.getByRole("checkbox", { name: "Pack" }));
    await user.click(dialog.getByRole("button", { name: "Add 1 thing" }));

    await waitFor(() =>
        expect(namesIn("goa")).toEqual([
            "Plan",
            "Ticket.pdf",
            "Trains",
            "Pack",
        ]),
    );
});

// Sections

/** "Plan" stands above "Day 1", which has the ticket and the website. "Day 2" is empty. */
function addSections() {
    const [goa] = backend.collections;
    goa.sections = [
        { id: "d1", title: "Day 1" },
        { id: "d2", title: "Day 2" },
    ];
    goa.things = goa.things.map((thing, index) => ({
        ...thing,
        sectionId: index === 0 ? null : "d1",
    }));
}

const moves = () =>
    backend.requests
        .filter(({ method, path }) => method === "PATCH" && /place-/.test(path))
        .map(({ path, body }) => [path.split("/").at(-1), body]);

test("a section has a name, and hides its things with one click", async () => {
    const user = open();
    await choose(user, "Add", "New section");
    await user.type(
        await screen.findByRole("textbox", { name: "Name" }),
        "Day 1{Enter}",
    );
    expect(
        await screen.findByRole("heading", { level: 2, name: "Day 1" }),
    ).toBeVisible();

    await choose(user, "More for Trains", "Move to section");
    await user.click(await screen.findByRole("button", { name: "Day 1" }));
    await waitFor(() =>
        expect(backend.collections[0].things.at(-1)).toMatchObject({
            name: "Trains",
            sectionId: "section-Day 1",
        }),
    );

    await user.click(screen.getByRole("button", { name: "Day 1" }));
    expect(screen.queryByRole("link", { name: /^Trains/ })).toBeNull();
    expect(screen.getByRole("link", { name: "Plan" })).toBeVisible();
});

test("a thing belongs to the heading above it", async () => {
    addSections();
    const user = open();

    await choose(user, "More for Trains", "Move down");
    await waitFor(() =>
        expect(moves()).toEqual([
            ["place-b1", { afterPlaceId: null, sectionId: "d2" }],
        ]),
    );
    expect(screen.getByText("Moved to the start of Day 2")).toBeInTheDocument();

    await choose(user, "More for Ticket.pdf", "Move up");
    await waitFor(() =>
        expect(moves().at(-1)).toEqual([
            "place-f1",
            { afterPlaceId: "place-n1" },
        ]),
    );
});

test("deleting a heading keeps its things", async () => {
    addSections();
    const user = open();

    await choose(
        user,
        "More for the section Day 1",
        "Delete only this heading",
    );

    await waitFor(() =>
        expect(screen.queryByRole("heading", { name: "Day 1" })).toBeNull(),
    );
    expect(await row("Trains")).toBeVisible();
});

// Steps

test("a collection with steps counts what the user ticked", async () => {
    const user = open();

    await choose(user, "More", "Turn into steps");
    await user.click(
        await screen.findByRole("checkbox", { name: "Step 2: Ticket.pdf" }),
    );

    expect(screen.getByText("1 of 3 steps ticked")).toBeVisible();
    await waitFor(() =>
        expect(backend.requests.at(-1)).toMatchObject({
            method: "PUT",
            path: "/collections/goa/ticks",
            body: { placeIds: ["place-f1"], isTicked: true },
        }),
    );
});

// Sharing

test("shares the collection, and shows the name only when the owner wants it", async () => {
    const user = open();
    await user.click(await screen.findByRole("button", { name: "Share" }));
    const box = within(
        await screen.findByRole("dialog", { name: "Share “Goa”" }),
    );
    expect(
        box.getByText(/never the things that you keep private/),
    ).toBeVisible();
    await user.click(box.getByRole("button", { name: "Create link" }));

    const showsName = await box.findByRole("switch", { name: "Show my name" });
    expect(showsName).not.toBeChecked();
    await user.click(showsName);

    await waitFor(() => expect(backend.collections[0].showsOwner).toBe(true));
    await user.click(box.getByRole("button", { name: "Close" }));
    expect(
        await screen.findByText("Others see what you add at once."),
    ).toBeVisible();
});

test("keeps one thing private", async () => {
    const user = open();

    await choose(user, "More for Plan", "Keep private");

    expect(
        await within(await row("Plan")).findByText("Only you can see this"),
    ).toBeVisible();
    await choose(user, "More for Plan", "Show to others");
    await waitFor(() =>
        expect(screen.queryByText("Only you can see this")).toBeNull(),
    );
});

test("says why others do not get something", async () => {
    backend.collections[0].things[1].hiddenBecause = "PROGRAM";
    open();

    expect(await row("Ticket.pdf")).toHaveTextContent(
        "a program can harm a device",
    );
});

// Tasks

test("ticks a task without opening it", async () => {
    backend.collections[1].things = [
        thingOf("TASK", "t1", {
            name: "Pack",
            task: { isDone: false, dueDate: null, dueTime: null },
        }),
    ];
    const user = open("home");

    await user.click(await screen.findByRole("checkbox", { name: /Pack/ }));

    await waitFor(() =>
        expect(
            backend.requests.filter(({ method }) => method === "PATCH"),
        ).toMatchObject([{ path: "/tasks/t1", body: { done: true } }]),
    );
});

// The collection itself

test("changes the name and the description", async () => {
    const user = open();

    await choose(user, "More", "Edit name and description");
    const name = await screen.findByRole("textbox", { name: "Name" });
    await user.clear(name);
    await user.type(name, "Goa 2027");
    await user.type(
        screen.getByRole("textbox", { name: /^What is it about/ }),
        "Our trip",
    );
    await user.click(screen.getByRole("button", { name: "Save changes" }));

    expect(
        await screen.findByRole("heading", { name: "Goa 2027" }),
    ).toBeVisible();
    expect(screen.getByText("Our trip")).toBeVisible();
});

test("deletes the collection, and brings it back", async () => {
    const user = open();

    await choose(user, "More", "Delete collection");

    await waitFor(() => expect(replace).toHaveBeenCalledWith("/collections"));
    expect(backend.collections.map(({ id }) => id)).toEqual(["home"]);
    expect(
        await screen.findByText("Everything that was in it is still there."),
    ).toBeVisible();

    await user.click(screen.getByRole("button", { name: "Undo" }));
    await waitFor(() => expect(namesIn("goa")).toHaveLength(3));
});

// Somebody else's collection

/** Mia shares "Goa", so it is not in the own list. */
function shareGoa(right: "VIEW" | "EDIT") {
    const goa = backend.collections[0];
    goa.access = fromMia(right);
    goa.sections = [{ id: "d1", title: "Day 1" }];
    goa.things = [
        ...goa.things,
        thingOf("LINK", "l1", {
            name: "Map",
            url: "https://veryplace.example/s/k7m2xq9r",
        }),
        thingOf("TASK", "t1", {
            name: "Pack",
            task: { isDone: false, dueDate: null, dueTime: null },
        }),
    ];
}

test("shows a collection to a person who can only view it", async () => {
    shareGoa("VIEW");
    open();

    expect(await row("Plan")).toBeVisible();
    expect(screen.getByText(/^Shared by Mia/)).toHaveTextContent(
        "You can view it.",
    );
    expect(screen.getByRole("link", { name: "Shared" })).toHaveAttribute(
        "href",
        "/shared",
    );
    expect(screen.queryByRole("button", { name: "Share" })).toBeNull();
    expect(screen.queryByRole("button", { name: /^(More|Move)/ })).toBeNull();
    expect(screen.queryByRole("checkbox")).toBeNull();
    expect(screen.queryByRole("textbox")).toBeNull();
});

test("opens a short link of somebody else, not its page", async () => {
    shareGoa("VIEW");
    open();

    await row("Plan");
    expect(
        await screen.findByRole("link", { name: /k7m2xq9r|Map/ }),
    ).toHaveAttribute("href", "https://veryplace.example/s/k7m2xq9r");
});

test("lets an editor change the order and tick tasks, but not decide who sees it", async () => {
    shareGoa("EDIT");
    const user = open();

    expect(await screen.findByRole("checkbox", { name: /Pack/ })).toBeVisible();
    expect(screen.getByText(/^Shared by Mia/)).toHaveTextContent(
        "You can edit it.",
    );
    await user.click(screen.getByRole("button", { name: "More for Trains" }));

    expect(await screen.findByRole("menuitem", { name: "Edit" })).toBeVisible();
    expect(screen.queryByRole("menuitem", { name: "Keep private" })).toBeNull();
    expect(
        screen.queryByRole("menuitem", { name: "Add to collection" }),
    ).toBeNull();
    expect(screen.queryByRole("button", { name: "Share" })).toBeNull();
});

test("tells an editor whose things these will be, before the first one", async () => {
    shareGoa("EDIT");
    const user = open();

    expect(
        await screen.findByText(/^What you add belongs to Mia/),
    ).toBeVisible();
    await user.click(screen.getByRole("button", { name: "Add" }));

    expect(
        await screen.findByRole("menuitem", { name: "New note" }),
    ).toHaveAttribute("href", "/notes/new?collection=goa");
    expect(
        screen.queryByRole("menuitem", { name: "New short link" }),
    ).toBeNull();
    expect(screen.queryByRole("menuitem", { name: "New text" })).toBeNull();
});

test("an editor adds a copy of an own thing, but never a short link", async () => {
    shareGoa("EDIT");
    backend.things.push(
        thingOf("LINK", "l9", { name: "My link" }),
        thingOf("NOTE", "n9", { name: "My list" }),
    );
    const user = open();

    await choose(user, "Add", "Something that I have");
    const dialog = within(await screen.findByRole("dialog"));

    expect(dialog.getByText(/^A copy goes into this collection/)).toBeVisible();
    expect(
        await dialog.findByRole("checkbox", { name: "My list" }),
    ).toBeVisible();
    expect(dialog.queryByRole("checkbox", { name: "My link" })).toBeNull();
});

test("says who added a thing", async () => {
    const [note, file, website] = backend.collections[0].things;
    note.addedBy = { isMe: false, person: mia };
    file.addedBy = { isMe: false, person: null };
    website.addedBy = { isMe: true, person: null };
    open();

    expect(await screen.findByText("Added by Mia")).toBeVisible();
    expect(screen.getByText("Added by somebody who left")).toBeVisible();
    expect(screen.getByText("Added by you")).toBeVisible();
});

test("an editor can undo the own take-out", async () => {
    shareGoa("EDIT");
    const user = open();

    await choose(user, "More for Ticket.pdf", "Take out of this collection");
    expect(
        await screen.findByText("Mia still has “Ticket.pdf”."),
    ).toBeVisible();
    await user.click(screen.getByRole("button", { name: "Undo" }));

    await waitFor(() => expect(namesIn("goa")?.[1]).toBe("Ticket.pdf"));
});

test("shows an editor who else is here", async () => {
    shareGoa("EDIT");
    const ravi = { name: "Ravi", username: null, photoUrl: null };
    backend.others = {
        owner: mia,
        people: [
            { person: ravi, right: "VIEW", isMe: false },
            { person: { ...ravi, name: "Asha" }, right: "EDIT", isMe: true },
        ],
    };
    const user = open();

    await user.click(
        await screen.findByRole("button", { name: "Who is here" }),
    );
    const dialog = within(await screen.findByRole("dialog"));

    expect(await dialog.findByText("Asha (you)")).toBeVisible();
    expect(dialog.getByText("Owner")).toBeVisible();
    expect(dialog.getByText("Can view")).toBeVisible();
});

test("the owner chooses a cover and a gallery, and pictures open large", async () => {
    backend.collections[0].things.push(
        thingOf("FILE", "p1", {
            name: "Beach.jpg",
            file: { contentType: "image/jpeg", sizeBytes: 2048 },
        }),
        thingOf("FILE", "p2", {
            name: "Sunset.png",
            file: { contentType: "image/png", sizeBytes: 2048 },
        }),
    );
    const user = open();

    await choose(user, "More", "Cover and look");
    await user.click(await screen.findByRole("radio", { name: "Waves" }));
    await user.click(screen.getByRole("radio", { name: "Gallery" }));
    await user.keyboard("{Escape}");

    const sent = backend.requests
        .filter(({ method }) => method === "PATCH")
        .map(({ body }) => body);
    expect(sent).toEqual([{ coverPattern: "WAVES" }, { look: "GALLERY" }]);

    await user.click(
        await screen.findByRole("button", { name: "Show Beach.jpg large" }),
    );
    const viewer = await screen.findByRole("dialog", { name: "Beach.jpg" });
    expect(within(viewer).getByRole("img")).toHaveAttribute(
        "src",
        "/api/v1/files/p1/preview",
    );
    await user.keyboard("{ArrowRight}");
    expect(
        await screen.findByRole("dialog", { name: "Sunset.png" }),
    ).toHaveTextContent("2 of 2");
});

test("somebody in the list follows the collection, and the owner sees only a number", async () => {
    backend.collections[0].access = fromMia("VIEW");
    const user = open();

    await user.click(
        await screen.findByRole("button", { name: "Get updates" }),
    );
    await waitFor(() =>
        expect(backend.requests).toContainEqual(
            expect.objectContaining({
                method: "PUT",
                path: "/collections/goa/follow",
            }),
        ),
    );
    expect(
        await screen.findByRole("button", { name: "Updates on" }),
    ).toBeVisible();
});

test("the owner and the people write comments, and somebody alone sees no box for them", async () => {
    const user = open();
    await screen.findByRole("heading", { level: 1, name: "Goa" });
    expect(
        screen.queryByRole("textbox", { name: "Write a comment" }),
    ).toBeNull();
    cleanup();

    backend.collections[0].access = fromMia("VIEW");
    backend.comments = [
        commentOf("c9", "Who books the train?", {
            isMine: false,
            canDelete: false,
            person: { name: "Mia", username: "mia", photoUrl: null },
        }),
    ];
    open();

    expect(await screen.findByText("Who books the train?")).toBeVisible();
    expect(
        screen.queryByRole("button", { name: "Delete the comment of Mia" }),
    ).toBeNull();

    await user.type(
        screen.getByRole("textbox", { name: "Write a comment" }),
        "I can do it{Enter}",
    );
    expect(await screen.findByText("I can do it")).toBeVisible();

    await user.click(
        screen.getByRole("button", { name: /^Delete the comment of/ }),
    );
    await user.click(
        await screen.findByRole("button", { name: "Delete comment" }),
    );
    await waitFor(() => expect(screen.queryByText("I can do it")).toBeNull());
});
