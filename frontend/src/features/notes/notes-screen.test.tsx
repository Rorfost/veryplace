import { act, screen, waitFor, within } from "@testing-library/react";
import { expect, test, vi } from "vitest";
import { mia } from "@/test/access-app";
import { asha } from "@/test/asha";
import {
    backend,
    installNotesApp,
    noteOf,
    noteRow,
    noteText,
    noteTitle,
    openNotes,
    renderNotes,
    waitUntilSaved,
    words,
} from "@/test/notes-app";
import { findDrafts, saveDraft } from "./saving/drafts";

vi.mock("next/navigation", () => import("@/test/next-address"));
vi.mock("next/link", () => import("@/test/next-link"));

installNotesApp();

const press = (name: string) => screen.getByRole("button", { name });
/** The editor moves the cursor a moment later, not at once. */
const waitForCursorInText = async () => {
    const text = await noteText();
    await waitFor(() => expect(text).toHaveFocus());
};
const writes = () =>
    backend.requests.filter(({ path }) => path.endsWith("/text"));

test("an empty note waits next to the list, and gets an address with the first letter", async () => {
    const user = await openNotes("/notes");
    await noteRow(/Trip/);
    expect(await noteRow(/^Call the electrician/)).toBeVisible();
    expect(screen.queryByText("Saved")).not.toBeInTheDocument();

    await user.type(noteTitle(), "Shopping{Enter}");
    await waitForCursorInText();
    expect(window.location.pathname).toMatch(/^\/notes\/[0-9a-f-]{36}$/);
    expect(noteTitle()).toHaveValue("Shopping");

    await waitUntilSaved();
    const created = backend.requests.find(
        ({ method }) => method === "POST",
    )!.body!;
    expect(created).toMatchObject({ title: "Shopping" });
    expect(window.location.pathname).toBe(`/notes/${created.id}`);
    expect(await noteRow(/^Shopping/)).toHaveAttribute("aria-current", "page");
    expect(localStorage).toHaveLength(0);

    // Another new note is really a new one.
    await user.click(await noteRow("New note"));
    expect(noteTitle()).toHaveValue("");
    await waitForCursorInText();
});

test("opens a note, saves a change and shows it in the list", async () => {
    const user = await openNotes("/notes/n1");
    expect(noteTitle()).toHaveValue("Trip");
    expect(await noteText()).toHaveTextContent("Six days by the sea");

    await user.type(noteTitle(), " to Goa");
    await waitUntilSaved();

    expect(writes()).toEqual([
        {
            method: "PATCH",
            path: "/notes/n1/text",
            query: new URLSearchParams(),
            body: expect.objectContaining({ title: "Trip to Goa", version: 1 }),
        },
    ]);
    expect(await noteRow(/^Trip to Goa/)).toBeVisible();
});

test("saves at once when the user opens another note", async () => {
    const user = await openNotes("/notes/n1");

    await user.type(noteTitle(), "!");
    await user.click(await noteRow(/^Call the electrician/));

    await waitFor(() => expect(backend.notes.get("n1")!.title).toBe("Trip!"));
    expect(await noteText()).toHaveTextContent("Call the electrician");
    expect(noteTitle()).toHaveValue("");

    await user.click(await noteRow(/^Trip!/));
    expect(noteTitle()).toHaveValue("Trip!");
});

test("pins a note", async () => {
    const user = await openNotes("/notes/n1");

    await user.click(press("Pin to the top"));

    expect(press("Pin to the top")).toHaveAttribute("aria-pressed", "true");
    expect(
        within(await noteRow(/^Trip/)).getByRole("img", { name: "Pinned" }),
    ).toBeVisible();
    await waitFor(() => expect(backend.notes.get("n1")!.pinned).toBe(true));
});

test("deletes a note, and Undo brings it back with the last words", async () => {
    const user = await openNotes("/notes/n1");

    await user.type(noteTitle(), "!");
    await user.click(press("More"));
    await user.click(
        await screen.findByRole("menuitem", { name: "Delete note" }),
    );

    await waitFor(() => expect(window.location.pathname).toBe("/notes"));
    await waitFor(() =>
        expect(
            screen.queryByRole("link", { name: /^Trip/ }),
        ).not.toBeInTheDocument(),
    );

    const message = (await screen.findByText("Note deleted")).closest(
        "[data-slot=toast]",
    ) as HTMLElement;
    await user.click(within(message).getByRole("button", { name: "Undo" }));

    await waitFor(() => expect(window.location.pathname).toBe("/notes/n1"));
    await waitFor(() => expect(noteTitle()).toHaveValue("Trip!"));
    expect(await noteRow(/^Trip!/)).toBeVisible();
});

test("keeps both texts when another device changed the note", async () => {
    const user = await openNotes("/notes/n1");
    backend.notes.set("n1", {
        ...noteOf("n1", "Mumbai", "From the phone"),
        version: 2,
    });

    await user.type(noteTitle(), " to Goa");
    expect(
        await screen.findByText(
            "This note changed on another device",
            undefined,
            { timeout: 4000 },
        ),
    ).toBeVisible();
    expect(backend.notes.get("n1")!.title).toBe("Mumbai");

    await user.click(press("Keep both"));
    await waitFor(() => expect(backend.notes.size).toBe(3), { timeout: 4000 });

    const second = [...backend.notes.values()].at(-1)!;
    expect(second.title).toBe("Trip to Goa");
    expect(window.location.pathname).toBe(`/notes/${second.id}`);
    expect(backend.notes.get("n1")!.title).toBe("Mumbai");
    await waitUntilSaved();
    expect(findDrafts(asha.id)).toEqual([]);
    expect(await noteRow(/^Mumbai/)).toHaveTextContent("From the phone");
});

test("says who changed the note, when it was another person", async () => {
    const user = await openNotes("/notes/n1");
    backend.notes.set("n1", {
        ...noteOf("n1", "Mumbai", "From Mia"),
        version: 2,
        isWrittenByMe: false,
        writtenBy: mia,
    });

    await user.type(noteTitle(), " to Goa");

    expect(
        await screen.findByText("Mia changed this note too", undefined, {
            timeout: 4000,
        }),
    ).toBeVisible();
    await user.click(press("Use the other text"));
    expect(await screen.findByText("Last changed by Mia")).toBeVisible();
});

test("or takes the other text", async () => {
    const user = await openNotes("/notes/n1");
    backend.notes.set("n1", {
        ...noteOf("n1", "Mumbai", "From the phone"),
        version: 2,
    });

    await user.type(noteTitle(), " to Goa");
    await user.click(
        await screen.findByRole(
            "button",
            { name: "Use the other text" },
            { timeout: 4000 },
        ),
    );

    expect(noteTitle()).toHaveValue("Mumbai");
    expect(await noteText()).toHaveTextContent("From the phone");
    expect(backend.notes.size).toBe(2);
    expect(findDrafts(asha.id)).toEqual([]);
});

test("brings back a note that another device deleted", async () => {
    const user = await openNotes("/notes/n1");
    backend.trash.set("n1", backend.notes.get("n1")!);
    backend.notes.delete("n1");

    await user.type(noteTitle(), " to Goa");
    await user.click(
        await screen.findByRole(
            "button",
            { name: "Bring it back" },
            { timeout: 4000 },
        ),
    );

    await waitFor(() =>
        expect(backend.notes.get("n1")!.title).toBe("Trip to Goa"),
    );
    await waitUntilSaved();
});

test("without a connection, the text stays in the browser and is sent later", async () => {
    const user = await openNotes("/notes/n1");
    backend.isOffline = true;

    await user.type(noteTitle(), " to Goa");
    expect(
        await screen.findByText(
            "We cannot reach VeryPlace right now",
            undefined,
            { timeout: 4000 },
        ),
    ).toBeVisible();
    expect(screen.getByText(/Your text is safe in this browser/)).toBeVisible();
    expect(findDrafts(asha.id)).toMatchObject([{ title: "Trip to Goa" }]);

    backend.isOffline = false;
    act(() => void window.dispatchEvent(new Event("online")));

    await waitUntilSaved();
    expect(backend.notes.get("n1")!.title).toBe("Trip to Goa");
    expect(findDrafts(asha.id)).toEqual([]);
});

test("sends the texts of the last visit, and shows the ones that need the user", async () => {
    const draft = { content: words("Written in the train"), version: 1 };
    backend.notes.set("n2", { ...backend.notes.get("n2")!, version: 7 });
    saveDraft(asha.id, { ...draft, noteId: "n1", title: "Goa" });
    saveDraft(asha.id, { ...draft, noteId: "n2", title: "Electrician" });

    const user = await openNotes("/notes");

    const waiting = await screen.findByText("Not saved yet", undefined, {
        timeout: 4000,
    });
    expect(backend.notes.get("n1")!.title).toBe("Goa");
    expect(backend.notes.get("n2")!.title).toBeNull();

    const alert = waiting.closest<HTMLElement>("[data-slot=alert]")!;
    expect(within(alert).getAllByRole("link")).toHaveLength(1);
    await user.click(within(alert).getByRole("link", { name: "Electrician" }));

    expect(noteTitle()).toHaveValue("Electrician");
    expect(
        await screen.findByText(
            "This note changed on another device",
            undefined,
            { timeout: 4000 },
        ),
    ).toBeVisible();
});

test("says so when a note does not exist", async () => {
    renderNotes("/notes/other");

    expect(await screen.findByText("This note does not exist")).toBeVisible();
});
