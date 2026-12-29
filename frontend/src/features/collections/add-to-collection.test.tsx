import { screen, waitFor, within } from "@testing-library/react";
import { expect, test, vi } from "vitest";
import {
    backend,
    installCollectionsApp,
    namesIn,
    openPage,
} from "@/test/collections-app";
import { ThingCollections } from "./add-to-collection-button";
import { BackToList } from "./back-to-collection";
import { SeveralToCollection } from "./existing-things-dialog";

vi.mock("next/navigation", () => import("@/test/next-address"));

installCollectionsApp();

const note = { kind: "NOTE", id: "n1" } as const;

test("shows the collections of a thing, adds it to one and takes it out", async () => {
    const user = openPage(<ThingCollections thing={note} />);

    await user.click(
        await screen.findByRole("button", { name: "Collections: Goa" }),
    );
    expect(await screen.findByRole("checkbox", { name: "Goa" })).toBeChecked();

    await user.click(screen.getByRole("checkbox", { name: "Home" }));
    await waitFor(() => expect(namesIn("home")).toEqual(["Plan"]));
    await waitFor(() =>
        expect(screen.getByRole("checkbox", { name: "Home" })).toBeChecked(),
    );

    await user.click(screen.getByRole("checkbox", { name: "Goa" }));
    await waitFor(() =>
        expect(namesIn("goa")).toEqual(["Ticket.pdf", "Trains"]),
    );
});

test("creates a collection from the name that finds nothing", async () => {
    const user = openPage(<ThingCollections thing={note} />);

    await user.click(
        await screen.findByRole("button", { name: /Collections/ }),
    );
    await user.type(
        await screen.findByRole("searchbox", {
            name: "Find or create a collection",
        }),
        "Course{Enter}",
    );

    await waitFor(() => expect(namesIn("new-Course")).toEqual(["Plan"]));
    expect(
        await screen.findByRole("checkbox", { name: "Course" }),
    ).toBeVisible();
});

test("a problem does not change the check", async () => {
    const user = openPage(<ThingCollections thing={note} />);
    await user.click(
        await screen.findByRole("button", { name: /Collections/ }),
    );
    const home = await screen.findByRole("checkbox", { name: "Home" });
    backend.isBroken = true;

    await user.click(home);

    expect(
        await screen.findByText("Problem: INTERNAL_SERVER_ERROR"),
    ).toBeVisible();
    expect(home).not.toBeChecked();
});

test("puts several things of a list into one collection", async () => {
    const user = openPage(<SeveralToCollection kind="NOTE" />);

    await user.click(screen.getByRole("button", { name: "Add to collection" }));
    const list = within(await screen.findByRole("dialog"));
    await user.click(await list.findByRole("checkbox", { name: "Plan" }));
    await user.click(list.getByRole("checkbox", { name: "Pack" }));
    await user.click(list.getByRole("button", { name: "Add 2 things" }));

    await user.click(await screen.findByRole("button", { name: "Home" }));

    await waitFor(() => expect(namesIn("home")).toEqual(["Plan", "Pack"]));
    expect(await screen.findByText("2 things added to “Home”")).toBeVisible();
    expect(
        backend.requests.find(({ path }) => path === "/search")?.body,
    ).toMatchObject({ words: "", kind: "NOTE" });
});

test("leads back to the collection where the user comes from", async () => {
    openPage(
        <BackToList href="/files">Files</BackToList>,
        "/files/f1?collection=goa",
    );

    expect(await screen.findByRole("link", { name: "Goa" })).toHaveAttribute(
        "href",
        "/collections/goa",
    );
});

test("leads back to the list without a collection, or when it is gone", async () => {
    openPage(
        <BackToList href="/files">Files</BackToList>,
        "/files/f1?collection=deleted",
    );

    expect(await screen.findByRole("link", { name: "Files" })).toHaveAttribute(
        "href",
        "/files",
    );
});
