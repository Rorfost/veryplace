import { screen, waitFor, within } from "@testing-library/react";
import { beforeEach, expect, test, vi } from "vitest";
import { asha } from "@/test/asha";
import {
    backend,
    installNotesApp,
    noteOf,
    noteRow,
    noteTitle,
    openNotes,
    waitUntilSaved,
} from "@/test/notes-app";
import { collections } from "@/test/some-collections";
import { findDrafts } from "../saving/drafts";

vi.mock("next/navigation", () => import("@/test/next-address"));
vi.mock("next/link", () => import("@/test/next-link"));

installNotesApp();

const button = (name: string | RegExp) => screen.findByRole("button", { name });
const picker = (name: string | RegExp) =>
    screen.findByRole("combobox", { name });
const choice = (name: string | RegExp) => screen.findByRole("option", { name });

beforeEach(() => {
    collections.items = [
        {
            id: "trips",
            name: "Trips",
            things: [{ kind: "NOTE", id: "n1" }],
            folderId: "old-trips",
        },
        { id: "work", name: "Work", things: [] },
    ];
    backend.tags = [
        { id: "home", name: "home" },
        { id: "sea", name: "sea" },
    ];
    backend.notes.set("n1", {
        ...noteOf("n1", "Trip", "Six days by the sea"),
        tagIds: ["sea"],
    });
});

test("shows the notes of a collection, and a new note goes into it", async () => {
    const user = await openNotes("/notes");
    await noteRow(/^Call the electrician/);

    await user.click(await picker("Show collection: All collections"));
    await user.click(await choice("Trips"));

    expect(window.location.search).toBe("?collection=trips");
    await waitFor(() =>
        expect(
            screen.queryByRole("link", { name: /^Call the electrician/ }),
        ).not.toBeInTheDocument(),
    );
    expect(await noteRow(/^Trip(?!s)/)).toBeVisible();

    await user.type(noteTitle(), "Packing");
    await waitUntilSaved();

    const created = [...backend.notes.values()].at(-1)!;
    expect(created).toMatchObject({ title: "Packing" });
    await waitFor(() =>
        expect(collections.items[0].things).toContainEqual({
            kind: "NOTE",
            id: created.id,
        }),
    );
    expect(await noteRow(/^Packing/)).toBeVisible();
    // The collection stays chosen.
    expect(window.location.search).toBe("?collection=trips");
    expect(await button("Collections: Trips")).toBeVisible();
});

test("an old address with a folder leads to its collection", async () => {
    await openNotes("/notes?folder=old-trips");

    await waitFor(() =>
        expect(window.location.search).toBe("?collection=trips"),
    );
    expect(await picker("Show collection: Trips")).toBeVisible();
});

test("an old address with a folder that is gone shows all notes", async () => {
    await openNotes("/notes?folder=gone");

    await waitFor(() => expect(window.location.search).toBe(""));
    expect(await noteRow(/^Call the electrician/)).toBeVisible();
});

test("shows all notes again when the collection does not exist anymore", async () => {
    await openNotes("/notes?collection=gone");

    expect(await noteRow(/^Call the electrician/)).toBeVisible();
    expect(await picker("Show collection: All collections")).toBeVisible();
});

test("gives a note more tags, and takes one off", async () => {
    const user = await openNotes("/notes/n1");

    await user.click(await picker("Tags: sea"));
    await user.click(await choice("home"));
    // The list stays open for the next one.
    await user.click(await choice("sea"));
    await user.keyboard("{Escape}");

    expect(await picker("Tags: home")).toBeVisible();
    await waitFor(() =>
        expect(backend.notes.get("n1")!.tagIds).toEqual(["home"]),
    );
    expect(await noteRow(/^Trip.*home$/)).toBeVisible();
});

test("a failed change goes back", async () => {
    const user = await openNotes("/notes/n1");
    backend.isOffline = true;

    await user.click(await picker("Tags: sea"));
    await user.click(await choice("home"));

    expect(await screen.findByText("That did not work")).toBeVisible();
    expect(await picker("Tags: sea")).toBeVisible();
});

test("renames and deletes a tag", async () => {
    const user = await openNotes("/notes?tag=sea");

    await user.click(await picker("Show tag: sea"));
    await user.click(await button("Edit tags"));
    await user.click(await button("Rename sea"));

    const name = await screen.findByRole("textbox", {
        name: "Name of the tag",
    });
    await user.clear(name);
    await user.type(name, "home{Enter}");
    expect(await screen.findByText("Problem: TAG_NAME_TAKEN")).toBeVisible();

    await user.clear(name);
    await user.type(name, "beach{Enter}");
    await user.click(await button("Delete beach"));

    const question = await screen.findByRole("alertdialog");
    expect(question).toHaveTextContent(/are not deleted/);
    await user.click(
        within(question).getByRole("button", { name: "Delete tag" }),
    );

    await waitFor(() => expect(backend.tags).toHaveLength(1));
    await waitFor(() => expect(screen.queryByRole("alertdialog")).toBeNull());
    await user.keyboard("{Escape}");

    // The list shows all notes, because its tag is gone.
    expect(await noteRow(/^Call the electrician/)).toBeVisible();
    expect(await picker("Show tag: All tags")).toBeVisible();
});

test("without a connection, a new note remembers its collection", async () => {
    const user = await openNotes("/notes?collection=work&tag=home");
    expect(await screen.findByText(/^No notes here yet/)).toBeVisible();
    backend.isOffline = true;

    await user.type(noteTitle(), "Report");

    await waitFor(
        () =>
            expect(findDrafts(asha.id)).toMatchObject([
                {
                    title: "Report",
                    groups: { collectionId: "work", tagIds: ["home"] },
                },
            ]),
        { timeout: 4000 },
    );
});
