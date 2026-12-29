import { screen, waitFor, within } from "@testing-library/react";
import type { UserEvent } from "@testing-library/user-event";
import { beforeEach, expect, test, vi } from "vitest";
import {
    backend,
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
    expect(screen.getByText("Moved to place 2 of 3")).toBeInTheDocument();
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
