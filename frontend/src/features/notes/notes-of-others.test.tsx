import { screen, waitFor } from "@testing-library/react";
import { expect, test, vi } from "vitest";
import { fromMia } from "@/test/access-app";
import {
    backend,
    installNotesApp,
    noteOf,
    noteText,
    noteTitle,
    openNotes,
    renderNotes,
    waitUntilSaved,
} from "@/test/notes-app";

vi.mock("next/navigation", () => import("@/test/next-address"));
vi.mock("next/link", () => import("@/test/next-link"));

installNotesApp();

/** The list has only the own notes, so this one is not in it. */
function shareNote(right: "VIEW" | "EDIT") {
    backend.notes.set("m1", {
        ...noteOf("m1", "Party plan", "Bring the lights"),
        access: fromMia(right),
    });
}

test("shows a note to a person who can only view it", async () => {
    shareNote("VIEW");
    renderNotes("/notes/m1");

    expect(await screen.findByRole("article")).toHaveTextContent(
        "Bring the lights",
    );
    expect(screen.getByRole("heading", { name: "Party plan" })).toBeVisible();
    expect(screen.getByText(/^Shared by Mia/)).toHaveTextContent(
        "You can view it.",
    );
    expect(screen.queryByRole("textbox", { name: "Title" })).toBeNull();
    expect(screen.queryByRole("button", { name: "Share" })).toBeNull();
    expect(backend.requests.filter(({ method }) => method !== "GET")).toEqual(
        [],
    );
});

test("lets an editor write, without the buttons of the owner", async () => {
    shareNote("EDIT");
    const user = await openNotes("/notes/m1");

    await user.type(noteTitle(), " 2027");
    await waitUntilSaved();

    expect(backend.notes.get("m1")!.title).toBe("Party plan 2027");
    expect(screen.getByText(/^Shared by Mia/)).toHaveTextContent(
        "You can edit it.",
    );
    expect(screen.queryByRole("button", { name: "Share" })).toBeNull();
    // The one above the list of the own notes stays.
    expect(
        screen.getAllByRole("button", { name: "Add to collection" }),
    ).toHaveLength(1);
});

test("keeps the text of an editor when the owner ends the access", async () => {
    shareNote("EDIT");
    const user = await openNotes("/notes/m1");
    backend.notes.delete("m1");

    await user.type(noteTitle(), " 2027");
    await user.click(
        await screen.findByRole(
            "button",
            { name: "Keep it as my own note" },
            { timeout: 4000 },
        ),
    );

    await waitFor(() =>
        expect(
            [...backend.notes.values()].find(
                ({ title }) => title === "Party plan 2027",
            ),
        ).toBeDefined(),
    );
    expect(await noteText()).toHaveTextContent("Bring the lights");
});
