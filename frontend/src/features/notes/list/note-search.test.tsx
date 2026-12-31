import { screen, waitFor, within } from "@testing-library/react";
import { expect, test, vi } from "vitest";
import {
    backend,
    installNotesApp,
    noteRow,
    noteText,
    openNotes,
} from "@/test/notes-app";
import { collections } from "@/test/some-collections";

vi.mock("next/navigation", () => import("@/test/next-address"));
vi.mock("next/link", () => import("@/test/next-link"));

installNotesApp();

const searchInput = () =>
    screen.getByRole("searchbox", { name: "Search your notes" });

const searches = () =>
    backend.requests
        .filter(({ path }) => path === "/notes")
        .map(({ query }) => query.get("search"));

test("finds notes while the user types, and marks the words", async () => {
    const user = await openNotes("/notes");
    await noteRow(/Trip/);

    await user.type(searchInput(), " sea ");

    await waitFor(() =>
        expect(screen.queryByRole("link", { name: /Call/ })).toBeNull(),
    );
    const found = await noteRow(/Trip/);
    expect(within(found).getByText("sea").tagName).toBe("MARK");
    expect(screen.getByText("1 note found")).toBeInTheDocument();

    // Not one request for each letter.
    expect(searches()).toEqual([null, "sea"]);

    // The words stay only on this page.
    expect(window.location.search).toBe("");
});

test("a found note opens, and the search stays", async () => {
    const user = await openNotes("/notes");
    await user.type(searchInput(), "electrician");
    await waitFor(() =>
        expect(screen.queryByRole("link", { name: /Trip/ })).toBeNull(),
    );

    await user.click(await noteRow(/Call/));

    expect(window.location.pathname).toBe("/notes/n2");
    await waitFor(async () =>
        expect(await noteText()).toHaveTextContent("Call the electrician"),
    );
    expect(searchInput()).toHaveValue("electrician");
    expect(screen.queryByRole("link", { name: /Trip/ })).toBeNull();
});

test("nothing found: one click shows all notes again", async () => {
    const user = await openNotes("/notes");
    await user.type(searchInput(), "piano");

    expect(await screen.findByText("Nothing found for “piano”.")).toBeVisible();
    await user.click(screen.getByRole("button", { name: "Clear search" }));

    await noteRow(/Trip/);
    expect(searchInput()).toHaveValue("");
    expect(searchInput()).toHaveFocus();
});

test("searches in the open collection, and then in all notes", async () => {
    collections.items = [{ id: "c1", name: "Work", things: [] }];
    const user = await openNotes("/notes?collection=c1");
    await screen.findByText(/No notes here yet/);

    await user.type(searchInput(), "sea");
    await screen.findByText("Nothing found here for “sea”.");

    await user.click(
        screen.getByRole("button", { name: "Search in all notes" }),
    );

    await noteRow(/Trip/);
    expect(searchInput()).toHaveValue("sea");
    expect(window.location.search).toBe("");
});
