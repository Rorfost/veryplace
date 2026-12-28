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
import { findDrafts } from "../saving/drafts";

vi.mock("next/navigation", () => import("@/test/next-address"));
vi.mock("next/link", () => import("@/test/next-link"));

installNotesApp();

const button = (name: string | RegExp) => screen.findByRole("button", { name });
const picker = (name: string | RegExp) =>
    screen.findByRole("combobox", { name });
const choice = (name: string | RegExp) => screen.findByRole("option", { name });

beforeEach(() => {
    backend.folders = [
        { id: "trips", name: "Trips", notes: 1 },
        { id: "work", name: "Work", notes: 0 },
    ];
    backend.tags = [
        { id: "home", name: "home" },
        { id: "sea", name: "sea" },
    ];
    backend.notes.set("n1", {
        ...noteOf("n1", "Trip", "Six days by the sea"),
        folderId: "trips",
        tagIds: ["sea"],
    });
});

test("shows the notes of a folder, and a new note goes into it", async () => {
    const user = await openNotes("/notes");
    await noteRow(/^Call the electrician/);

    await user.click(await picker("Show folder: All folders"));
    await user.click(await choice(/Trips/));

    expect(window.location.search).toBe("?folder=trips");
    await waitFor(() =>
        expect(
            screen.queryByRole("link", { name: /^Call the electrician/ }),
        ).not.toBeInTheDocument(),
    );
    expect(await noteRow(/^Trip/)).toBeVisible();

    await user.type(noteTitle(), "Packing");
    await waitUntilSaved();

    const created = [...backend.notes.values()].at(-1)!;
    expect(created).toMatchObject({ title: "Packing", folderId: "trips" });
    expect(await noteRow(/^Packing/)).toBeVisible();
    // The folder stays chosen.
    expect(window.location.search).toBe("?folder=trips");
    expect(await picker("Folder: Trips")).toBeVisible();
});

test("shows all notes again when the folder does not exist anymore", async () => {
    await openNotes("/notes?folder=gone");

    expect(await noteRow(/^Call the electrician/)).toBeVisible();
    expect(await picker("Show folder: All folders")).toBeVisible();
});

test("moves a note to a new folder", async () => {
    const user = await openNotes("/notes/n1");

    await user.click(await picker("Folder: Trips"));
    await user.type(
        await screen.findByRole("combobox", {
            name: "Find or create a folder",
        }),
        "Summer",
    );
    await user.click(await choice("Create “Summer”"));

    expect(await picker("Folder: Summer")).toBeVisible();
    await waitFor(() =>
        expect(backend.notes.get("n1")!.folderId).toBe("folders-Summer"),
    );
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

test("a failed move goes back", async () => {
    const user = await openNotes("/notes/n1");
    backend.isOffline = true;

    await user.click(await picker("Folder: Trips"));
    await user.click(await choice("No folder"));

    expect(await screen.findByText("That did not work")).toBeVisible();
    expect(await picker("Folder: Trips")).toBeVisible();
});

test("renames and deletes a folder", async () => {
    const user = await openNotes("/notes?folder=trips");

    await user.click(await picker("Show folder: Trips"));
    await user.click(await button("Edit folders"));
    await user.click(await button("Rename Trips"));

    const name = await screen.findByRole("textbox", {
        name: "Name of the folder",
    });
    await user.clear(name);
    await user.type(name, "Work{Enter}");
    expect(
        await screen.findByText("Problem: NOTE_FOLDER_NAME_TAKEN"),
    ).toBeVisible();

    await user.clear(name);
    await user.type(name, "Holidays{Enter}");
    await user.click(await button("Delete Holidays"));

    const question = await screen.findByRole("alertdialog");
    expect(question).toHaveTextContent("The notes in it are not deleted.");
    await user.click(
        within(question).getByRole("button", { name: "Delete folder" }),
    );

    await waitFor(() => expect(backend.folders).toHaveLength(1));
    await waitFor(() => expect(screen.queryByRole("alertdialog")).toBeNull());
    await user.keyboard("{Escape}");

    // The list shows all notes, because its folder is gone.
    expect(await noteRow(/^Call the electrician/)).toBeVisible();
    expect(await picker("Show folder: All folders")).toBeVisible();
});

test("without a connection, a new note remembers its folder", async () => {
    const user = await openNotes("/notes?folder=work&tag=home");
    expect(await screen.findByText(/^No notes here yet/)).toBeVisible();
    backend.isOffline = true;

    await user.type(noteTitle(), "Report");

    await waitFor(
        () =>
            expect(findDrafts(asha.id)).toMatchObject([
                {
                    title: "Report",
                    groups: { folderId: "work", tagIds: ["home"] },
                },
            ]),
        { timeout: 4000 },
    );
});
