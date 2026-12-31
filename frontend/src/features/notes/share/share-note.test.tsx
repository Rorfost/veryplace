import { screen, waitFor, within } from "@testing-library/react";
import { expect, test, vi } from "vitest";
import {
    backend,
    installNotesApp,
    noteRow,
    noteTitle,
    openNotes,
    waitUntilSaved,
} from "@/test/notes-app";
import { someShare } from "@/test/some-file";

vi.mock("next/navigation", () => import("@/test/next-address"));
vi.mock("next/link", () => import("@/test/next-link"));

installNotesApp();

const press = (name: string) => screen.getByRole("button", { name });
const share = (changes = {}) => {
    const note = backend.notes.get("n1")!;
    backend.notes.set("n1", { ...note, share: { ...someShare, ...changes } });
};
const shareRequests = () =>
    backend.requests
        .filter(({ path }) => path === "/notes/n1/share")
        .map(({ method, body }) => [method, body]);

test("shares a private note, and says what others see before the click", async () => {
    const user = await openNotes("/notes/n1");

    await user.click(press("Share"));
    const box = within(
        await screen.findByRole("dialog", { name: "Share “Trip”" }),
    );
    expect(box.getByText("Only you")).toBeVisible();
    expect(box.getByText(/never its collections or tags/)).toBeVisible();
    expect(shareRequests()).toEqual([]);

    await user.click(box.getByRole("button", { name: "Create link" }));

    expect(await box.findByText("Anyone with the link")).toBeVisible();
    expect(box.getByText("veryplace.example/s/f1l3abcd")).toBeVisible();
    expect(box.getByRole("button", { name: "Copy link" })).toHaveFocus();
    expect(shareRequests()).toEqual([["POST", {}]]);

    // The open note and the list say it too.
    await user.click(box.getByRole("button", { name: "Close" }));
    await waitFor(() => expect(press("Shared")).toBeVisible());
    expect(
        within(await noteRow(/Trip/)).getByRole("img", { name: "Shared" }),
    ).toBeVisible();
});

test("only me stops the link, and it can work again", async () => {
    share();
    const user = await openNotes("/notes/n1");

    await user.click(press("Shared"));
    await user.click(await screen.findByRole("button", { name: "Only me" }));
    expect(await screen.findByText("Only you")).toBeVisible();

    await user.click(press("Share again"));
    expect(await screen.findByText("Anyone with the link")).toBeVisible();
    expect(shareRequests()).toEqual([
        ["PATCH", { turnedOff: true }],
        ["PATCH", { turnedOff: false }],
    ]);
});

test("deletes only the link, after a question", async () => {
    share({ status: "TURNED_OFF" });
    const user = await openNotes("/notes/n1");

    await user.click(press("Share"));
    await user.click(
        await screen.findByRole("button", { name: "Delete link" }),
    );
    const question = await screen.findByRole("alertdialog");
    expect(question).toHaveTextContent("Your note stays.");
    await user.click(
        within(question).getByRole("button", { name: "Delete link" }),
    );

    expect(
        await screen.findByRole("button", { name: "Create link" }),
    ).toBeVisible();
    expect(shareRequests()).toEqual([["DELETE", undefined]]);
    expect(backend.notes.has("n1")).toBe(true);
});

test("shows the link that another tab made", async () => {
    const user = await openNotes("/notes/n1");
    await user.click(press("Share"));
    const create = await screen.findByRole("button", { name: "Create link" });

    share();
    await user.click(create);

    expect(
        await screen.findByText("veryplace.example/s/f1l3abcd"),
    ).toBeVisible();
});

test("loads the numbers only when the user wants to see them", async () => {
    share({ openCount: 3 });
    const user = await openNotes("/notes/n1");
    const wasAsked = () =>
        backend.requests.some(({ path }) => path === "/notes/n1/analytics");

    await user.click(press("Shared"));
    const numbers = await screen.findByText("3 opens");
    expect(wasAsked()).toBe(false);

    await user.click(numbers);
    await waitFor(() => expect(wasAsked()).toBe(true));
});

test("writing does not change the link", async () => {
    share();
    const user = await openNotes("/notes/n1");

    await user.type(noteTitle(), " to Goa");
    await waitUntilSaved();

    expect(press("Shared")).toBeVisible();
    expect(
        within(await noteRow(/Trip to Goa/)).getByRole("img", {
            name: "Shared",
        }),
    ).toBeVisible();
});
