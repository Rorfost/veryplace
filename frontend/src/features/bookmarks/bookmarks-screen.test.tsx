import { fireEvent, screen, waitFor, within } from "@testing-library/react";
import type { UserEvent } from "@testing-library/user-event";
import { expect, test, vi } from "vitest";
import {
    backend,
    bookmarkRow,
    changesOf,
    installBookmarksApp,
    openBookmarks,
} from "@/test/bookmarks-app";

vi.mock("next/navigation", () => import("@/test/next-address"));

installBookmarksApp();

const address = () =>
    screen.getByRole("textbox", { name: "Address of a website" });

async function choose(user: UserEvent, action: string, name = "Trains to Goa") {
    await user.click(
        await screen.findByRole("button", { name: `More for ${name}` }),
    );
    await user.click(await screen.findByRole("menuitem", { name: action }));
}

// List

test("shows the bookmarks, and opens them in a new tab", async () => {
    openBookmarks();

    const trains = await bookmarkRow(/Trains to Goa/);
    expect(trains).toHaveAttribute("href", "https://www.trains.example/goa");
    expect(trains).toHaveAttribute("target", "_blank");
    expect(trains).toHaveAttribute("rel", "noreferrer");

    const row = trains.closest("li")!;
    expect(row).toHaveTextContent("trains.example");
    expect(row).toHaveTextContent("Every train, every day");
    await waitFor(() => expect(row).toHaveTextContent("Trips"));
    await waitFor(() => expect(row).toHaveTextContent("sea"));

    // Without a title, the address takes its place.
    expect(await bookmarkRow(/^news\.example/)).toBeVisible();
});

test("explains an empty list", async () => {
    backend.bookmarks = [];
    openBookmarks();

    expect(
        await screen.findByText(/^Your bookmarks will be here/),
    ).toBeVisible();
});

test("shows the bookmarks of one folder, and leads back to all", async () => {
    const user = openBookmarks("/bookmarks?folder=trips");

    expect(await bookmarkRow(/Trains to Goa/)).toBeVisible();
    expect(screen.queryByRole("link", { name: /^news/ })).toBeNull();

    await choose(user, "Delete");
    await user.click(
        await screen.findByRole("button", { name: "Show all bookmarks" }),
    );

    expect(window.location.search).toBe("");
    expect(await bookmarkRow(/^news\.example/)).toBeVisible();
});

// Save

test("saves a website, and shows its title a moment later", async () => {
    const user = openBookmarks("/bookmarks?folder=trips&tag=sea");
    await bookmarkRow(/Trains to Goa/);

    await user.type(address(), "buses.example{Enter}");

    expect(await bookmarkRow(/^buses\.example/)).toBeVisible();
    expect(screen.getByText("Getting the title…")).toBeVisible();
    expect(address()).toHaveValue("");
    expect(address()).toHaveFocus();

    const [saved] = backend.bookmarks;
    // It goes into the list that the user sees.
    expect(saved).toMatchObject({ folderId: "trips", tagIds: ["sea"] });

    Object.assign(saved, { title: "Buses to Goa", lookingUp: false });

    expect(
        await screen.findByRole(
            "link",
            { name: /^Buses to Goa/ },
            { timeout: 4000 },
        ),
    ).toBeVisible();
    expect(screen.queryByText("Getting the title…")).toBeNull();
});

test("says when the user has the website already", async () => {
    const user = openBookmarks();
    await bookmarkRow(/^news\.example/);

    await user.type(address(), "news.example{Enter}");

    expect(
        await screen.findByText("You already have this bookmark"),
    ).toBeVisible();
    expect(backend.bookmarks).toHaveLength(2);

    await user.click(screen.getByRole("button", { name: "Edit" }));

    expect(
        within(await screen.findByRole("dialog")).getByRole("textbox", {
            name: "Address",
        }),
    ).toHaveValue("https://news.example/");
});

test("never mixes two bookmarks in one dialog", async () => {
    const user = openBookmarks();
    await bookmarkRow(/^news\.example/);
    await user.type(address(), "news.example{Enter}");
    const toastAction = await screen.findByRole("button", { name: "Edit" });

    await choose(user, "Edit");
    const dialog = await screen.findByRole("dialog", {
        name: "Edit bookmark",
    });
    const title = () => within(dialog).getByRole("textbox", { name: "Title" });
    expect(title()).toHaveValue("Trains to Goa");

    // The message with the other bookmark is still there.
    fireEvent.click(toastAction);

    await waitFor(() => expect(title()).toHaveValue(""));
});

test("explains a wrong address next to it, until the user changes it", async () => {
    const user = openBookmarks();
    await bookmarkRow(/Trains to Goa/);

    await user.type(address(), "hello{Enter}");

    expect(
        await screen.findByText("Problem: INVALID_BOOKMARK_ADDRESS"),
    ).toBeVisible();
    expect(address()).toHaveValue("hello");
    expect(address()).toBeInvalid();

    await user.type(address(), ".example");

    expect(screen.queryByText("Problem: INVALID_BOOKMARK_ADDRESS")).toBeNull();
});

test("keeps the address when it cannot be saved", async () => {
    const user = openBookmarks();
    await bookmarkRow(/Trains to Goa/);
    backend.isBroken = true;

    await user.type(address(), "buses.example{Enter}");

    expect(await screen.findByText("That did not work")).toBeVisible();
    expect(address()).toHaveValue("buses.example");
});

// Change

test("changes a bookmark", async () => {
    const user = openBookmarks();
    await choose(user, "Edit");
    const dialog = within(await screen.findByRole("dialog"));

    const title = dialog.getByRole("textbox", { name: "Title" });
    await user.clear(title);
    await user.type(title, " Trains in India ");
    await user.clear(dialog.getByRole("textbox", { name: "Description" }));
    await user.click(
        await dialog.findByRole("combobox", { name: "Tags: sea" }),
    );
    await user.click(await screen.findByRole("option", { name: "sea" }));
    await user.keyboard("{Escape}");
    await user.click(dialog.getByRole("button", { name: "Save changes" }));

    expect(await bookmarkRow(/^Trains in India/)).toBeVisible();
    expect(changesOf("b1")).toEqual([
        {
            url: "https://www.trains.example/goa",
            title: "Trains in India",
            description: null,
            folderId: "trips",
            tagIds: [],
        },
    ]);
    await waitFor(() => expect(screen.queryByRole("dialog")).toBeNull());
});

test("moves a bookmark to a new folder", async () => {
    const user = openBookmarks();
    await choose(user, "Edit", "news.example");
    const dialog = within(await screen.findByRole("dialog"));

    await user.click(
        dialog.getByRole("combobox", { name: "Move to a folder" }),
    );
    await user.type(
        await screen.findByRole("combobox", {
            name: "Find or create a folder",
        }),
        "News",
    );
    await user.click(
        await screen.findByRole("option", { name: "Create “News”" }),
    );
    expect(
        await dialog.findByRole("combobox", { name: "Folder: News" }),
    ).toBeVisible();
    await user.click(dialog.getByRole("button", { name: "Save changes" }));

    // An empty title asks the website again.
    await waitFor(() =>
        expect(changesOf("b2")).toMatchObject([
            { title: null, folderId: "News" },
        ]),
    );
});

test("explains why an address cannot change", async () => {
    const user = openBookmarks();
    await choose(user, "Edit");
    const dialog = within(await screen.findByRole("dialog"));

    const url = dialog.getByRole("textbox", { name: "Address" });
    await user.clear(url);
    await user.click(dialog.getByRole("button", { name: "Save changes" }));
    expect(await dialog.findByText("Enter a web address.")).toBeVisible();

    await user.type(url, "https://news.example/");
    await user.click(dialog.getByRole("button", { name: "Save changes" }));
    expect(await dialog.findByText("Problem: BOOKMARK_EXISTS")).toBeVisible();
    expect(url).toHaveFocus();
});

// Other actions

test("deletes a bookmark, and brings it back", async () => {
    const user = openBookmarks();

    await choose(user, "Delete");

    expect(await screen.findByText("Bookmark deleted")).toBeVisible();
    expect(screen.queryByRole("link", { name: /Trains to Goa/ })).toBeNull();

    await user.click(screen.getByRole("button", { name: "Undo" }));

    expect(await bookmarkRow(/Trains to Goa/)).toBeVisible();
});

test("keeps a bookmark that cannot be deleted", async () => {
    const user = openBookmarks();
    await bookmarkRow(/Trains to Goa/);
    backend.isBroken = true;

    await choose(user, "Delete");

    expect(await screen.findByText("That did not work")).toBeVisible();
    expect(await bookmarkRow(/Trains to Goa/)).toBeVisible();
});

test("copies the address", async () => {
    const user = openBookmarks();

    await choose(user, "Copy address");

    expect(await screen.findByText("Address copied")).toBeVisible();
    expect(await navigator.clipboard.readText()).toBe(
        "https://www.trains.example/goa",
    );
});
