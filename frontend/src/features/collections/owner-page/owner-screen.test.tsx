import { screen, waitFor, within } from "@testing-library/react";
import { expect, test, vi } from "vitest";
import { fromMia, mia, personOf } from "@/test/access-app";
import {
    backend,
    installCollectionsApp,
    namesIn,
    openPage,
    thingOf,
} from "@/test/collections-app";
import { someShare } from "@/test/some-file";
import type { HistoryEntry } from "./history";
import { OwnerScreen } from "./owner-screen";

vi.mock("next/navigation", () => import("@/test/next-address"));
vi.mock("next/link", () => import("@/test/next-link"));

installCollectionsApp();

const open = () =>
    openPage(<OwnerScreen collectionId="goa" />, "/collections/goa/people");

const entryOf = (
    id: string,
    details: Partial<HistoryEntry> = {},
): HistoryEntry => ({
    id,
    action: "ADDED",
    by: { isMe: false, person: mia },
    happenedAt: "2027-01-03T10:00:00Z",
    kind: "NOTE",
    thingId: "n1",
    exists: true,
    name: "Plan",
    placeId: null,
    canPutBack: false,
    ...details,
});

/** Mia is in the list, and added two things. */
function addMia() {
    backend.access = {
        ...backend.access,
        people: [personOf("p1", { person: mia, right: "EDIT" })],
    };
    backend.collections[0].things.push(
        thingOf("NOTE", "n8", {
            name: "Food",
            addedBy: { isMe: false, person: mia },
        }),
        thingOf("NOTE", "n9", {
            name: "Music",
            addedBy: { isMe: false, person: mia },
        }),
    );
}

const lastChanges = () =>
    backend.requests
        .filter(({ method }) => method !== "GET")
        .map(({ method, path }) => `${method} ${path}`);

async function removeMia(user: ReturnType<typeof open>) {
    await user.click(
        await screen.findByRole("button", { name: "Mia: Can edit" }),
    );
    await user.click(await screen.findByRole("menuitem", { name: /^Remove/ }));
}

test("shows who did what, also when something or somebody is gone", async () => {
    backend.history = [
        entryOf("1"),
        entryOf("2", { action: "CHANGED", by: { isMe: true, person: null } }),
        entryOf("3", {
            action: "TAKEN_OUT",
            by: { isMe: false, person: null },
            exists: false,
            name: null,
        }),
    ];
    open();

    const history = within(
        await screen.findByRole("region", { name: "History" }),
    );
    const rows = await history.findAllByRole("listitem");

    expect(rows[0]).toHaveTextContent("Mia added Plan");
    expect(rows[1]).toHaveTextContent("You changed Plan");
    expect(rows[2]).toHaveTextContent(
        "Somebody who left took out a note that is deleted",
    );
    expect(history.getByText(/After 90 days/)).toBeVisible();
    expect(history.queryByRole("button", { name: "Put back" })).toBeNull();
});

test("puts back what somebody took out", async () => {
    const [note] = backend.collections[0].things.splice(0, 1);
    backend.takenOut = [{ thing: note, index: 0 }];
    backend.history = [
        entryOf("1", {
            action: "TAKEN_OUT",
            placeId: note.placeId,
            canPutBack: true,
        }),
    ];
    const user = open();

    await user.click(await screen.findByRole("button", { name: "Put back" }));

    await waitFor(() =>
        expect(namesIn("goa")).toEqual(["Plan", "Ticket.pdf", "Trains"]),
    );
});

test("removes a person together with everything that this person added", async () => {
    addMia();
    const user = open();
    await removeMia(user);

    const dialog = within(await screen.findByRole("dialog"));
    // There is no link, so there is nothing to turn off.
    expect(dialog.queryByRole("checkbox", { name: /link/ })).toBeNull();
    await user.click(
        dialog.getByRole("checkbox", {
            name: /^Also delete the 2 things that Mia added/,
        }),
    );
    await user.click(dialog.getByRole("button", { name: "Remove Mia" }));

    expect(await screen.findByText("Mia is removed")).toBeVisible();
    expect(screen.getByText("2 things went to your trash.")).toBeVisible();
    expect(lastChanges()).toEqual([
        "DELETE /access/COLLECTION/goa/people/p1",
        "DELETE /collections/goa/people/p1/things",
    ]);
});

test("keeps the things without that choice, and can turn off the link", async () => {
    addMia();
    backend.collections[0].share = { ...someShare };
    const user = open();
    await removeMia(user);

    const dialog = within(await screen.findByRole("dialog"));
    await user.click(
        dialog.getByRole("checkbox", { name: /^Also turn off the link/ }),
    );
    await user.click(dialog.getByRole("button", { name: "Remove Mia" }));

    await waitFor(() =>
        expect(lastChanges()).toEqual([
            "DELETE /access/COLLECTION/goa/people/p1",
            "PATCH /collections/goa/share",
        ]),
    );
    expect(namesIn("goa")).toContain("Food");
});

test("one switch closes the collection for everybody else, and opens it again", async () => {
    addMia();
    const user = open();
    const closing = () =>
        screen.findByRole("switch", { name: "Close for everybody else" });

    await user.click(await closing());
    await waitFor(async () => expect(await closing()).toBeChecked());
    expect(
        screen.queryByRole("list", { name: "People with access" }),
    ).toBeNull();

    await user.click(await closing());
    expect(
        await screen.findByRole("list", { name: "People with access" }),
    ).toBeVisible();
});

test("is only for the owner", async () => {
    backend.collections[0].access = fromMia("EDIT");
    open();

    expect(
        await screen.findByText(/^Only the owner of this collection/),
    ).toBeVisible();
    expect(screen.queryByRole("region", { name: "History" })).toBeNull();
});
