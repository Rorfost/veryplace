import { screen, waitFor, within } from "@testing-library/react";
import { beforeEach, expect, test, vi } from "vitest";
import {
    backend,
    installNotesApp,
    noteTitle,
    openNotes,
    words,
} from "@/test/notes-app";

vi.mock("next/navigation", () => import("@/test/next-address"));
vi.mock("next/link", () => import("@/test/next-link"));

installNotesApp();

const oldVersion = (id: string, title: string, text: string) => ({
    id,
    title,
    text,
    content: words(text),
    writtenAt: "2027-01-02T09:30:00Z",
    isMine: true,
    writtenBy: null,
});

beforeEach(() => {
    backend.versions = [
        oldVersion("v2", "Trip", "Five days by the sea"),
        {
            ...oldVersion("v1", "Goa", "Four days"),
            isMine: false,
            writtenBy: { name: "Ravi", username: "ravi", photoUrl: null },
        },
    ];
});

async function openVersions() {
    const user = await openNotes("/notes/n1");

    await user.click(await screen.findByRole("button", { name: "More" }));
    await user.click(
        await screen.findByRole("menuitem", { name: "Old versions" }),
    );

    return user;
}

const dialog = () => screen.findByRole("dialog", { name: "Old versions" });

test("shows an older text and who wrote it, and brings it back", async () => {
    const user = await openVersions();
    const window = within(await dialog());

    await waitFor(() =>
        expect(
            window.getByRole("region", { name: "Text of the old version" }),
        ).toHaveTextContent("Five days by the sea"),
    );
    await user.click(await window.findByRole("button", { name: /By Ravi$/ }));
    expect(await window.findByRole("heading", { name: "Goa" })).toBeVisible();

    await user.click(window.getByRole("button", { name: "Bring back" }));

    expect(await screen.findByText("The old version is back")).toBeVisible();
    await waitFor(() => expect(noteTitle()).toHaveValue("Goa"));
    expect(screen.getByText("Four days", { selector: "p" })).toBeVisible();
});

test("deletes one version, and then all of them", async () => {
    const user = await openVersions();
    const window = within(await dialog());

    await user.click(await window.findByRole("button", { name: "Delete" }));
    await user.click(
        await screen.findByRole("button", { name: "Delete version" }),
    );
    await waitFor(() =>
        expect(backend.versions.map(({ id }) => id)).toEqual(["v1"]),
    );

    await user.click(await window.findByRole("button", { name: "Delete all" }));
    await user.click(
        within(await screen.findByRole("alertdialog")).getByRole("button", {
            name: "Delete all",
        }),
    );

    expect(
        await screen.findByText(/There is no old version yet/),
    ).toBeVisible();
    expect(backend.versions).toEqual([]);
});
