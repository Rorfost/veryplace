import { act, fireEvent, screen, waitFor } from "@testing-library/react";
import { expect, test, vi } from "vitest";
import { fakeUploads } from "@/test/fake-uploads";
import {
    backend,
    installCollectionsApp,
    namesIn,
    openPage,
} from "@/test/collections-app";
import { OneBox } from "./one-box";

vi.mock("next/navigation", () => import("@/test/next-address"));

installCollectionsApp();

const open = (collectionId?: string) =>
    openPage(<OneBox collectionId={collectionId} />);

const box = () =>
    screen.getByRole("textbox", { name: "Paste, type or drop anything" });

const button = (name: string) => screen.findByRole("button", { name });

/** Every change, such as "POST /notes". */
const changes = () =>
    backend.requests
        .filter(({ method }) => method !== "GET")
        .map(({ method, path }) => `${method} ${path}`);

function paste(
    text: string,
    files: File[] = [],
    target: Element = document.body,
) {
    const event = new Event("paste", { bubbles: true, cancelable: true });
    Object.assign(event, { clipboardData: { getData: () => text, files } });

    act(() => void target.dispatchEvent(event));
}

test("a text becomes a note, also with several lines", async () => {
    const user = open("home");

    await user.type(box(), "Pack{Shift>}{Enter}{/Shift}Swimsuit");
    expect(await button("Save note")).toBeVisible();
    await user.keyboard("{Enter}");

    expect(await screen.findByText("Note saved:")).toBeVisible();
    expect(box()).toHaveValue("");
    expect(box()).toHaveFocus();
    expect(changes()).toEqual(["POST /notes", "POST /collections/home/things"]);
    expect(
        backend.requests.find(({ path }) => path === "/notes")?.body,
    ).toMatchObject({
        content: {
            content: [
                { content: [{ type: "text", text: "Pack" }] },
                { content: [{ type: "text", text: "Swimsuit" }] },
            ],
        },
    });
});

test("several addresses become several bookmarks", async () => {
    const user = open();

    await user.click(box());
    await user.paste("a.example\nb.example");
    await user.click(await button("Save 2 bookmarks"));

    expect(await screen.findByText("2 bookmarks saved")).toBeVisible();
    expect(changes()).toEqual(["POST /bookmarks", "POST /bookmarks"]);
});

test("a click makes something else from it", async () => {
    const user = open("home");
    await user.type(box(), "Call Ravi{Enter}");

    await user.click(await button("Make it a task"));

    expect(await screen.findByText("Task saved:")).toBeVisible();
    await waitFor(() => expect(namesIn("home")).toContain("Call Ravi"));
    // The note is gone only after the task is there.
    expect(changes().slice(2)).toEqual([
        "POST /tasks",
        "POST /collections/home/things",
        expect.stringMatching(/^DELETE \/notes\//),
    ]);
});

test("undo takes it back", async () => {
    const user = open();
    await user.type(box(), "Call Ravi{Enter}");

    await user.click(await button("Undo"));

    await waitFor(() => expect(screen.queryByText("Note saved:")).toBeNull());
    expect(changes().at(-1)).toMatch(/^DELETE \/notes\//);
});

test("a website that the user has already has no undo", async () => {
    backend.hasAllBookmarks = true;
    const user = open();
    await user.type(box(), "a.example{Enter}");

    expect(
        await screen.findByText("You already have this bookmark:"),
    ).toBeVisible();
    expect(screen.queryByRole("button", { name: "Undo" })).toBeNull();
});

test("the text comes back when it cannot be saved", async () => {
    const user = open();
    backend.isBroken = true;

    await user.type(box(), "Call Ravi{Enter}");

    expect(await screen.findByText("That did not work")).toBeVisible();
    expect(box()).toHaveValue("Call Ravi");
});

test("a password is not saved, and can become a secret", async () => {
    const user = open();

    await user.type(box(), "xK9!mPq2{Enter}");

    expect(
        await screen.findByRole("group", {
            name: "This looks like a password",
        }),
    ).toBeVisible();
    expect(changes()).toEqual([]);

    await user.click(await button("Make a secret link"));
    expect(
        await screen.findByRole("textbox", { name: "Your secret" }),
    ).toHaveValue("xK9!mPq2");
    expect(changes()).toEqual([]);
});

test("the user decides if a password is only a note", async () => {
    const user = open();
    await user.type(box(), "Password: hello{Enter}");

    await user.click(await button("Save as a note"));

    expect(await screen.findByText("Note saved:")).toBeVisible();
    expect(
        screen.queryByRole("group", { name: "This looks like a password" }),
    ).toBeNull();
});

// Paste and files

test("pasting works anywhere on the page", async () => {
    open();

    paste("a.example");

    expect(await screen.findByText("Bookmark saved:")).toBeVisible();
});

test("pasting into another field does not save anything", async () => {
    openPage(
        <>
            <OneBox />
            <input aria-label="Other" />
        </>,
    );

    paste("a.example", [], screen.getByRole("textbox", { name: "Other" }));

    expect(changes()).toEqual([]);
});

test("uploads pasted and chosen files into the collection, with undo", async () => {
    const uploads = fakeUploads();
    const user = open("home");
    const file = new File(["x"], "plan.txt");

    paste("plan.txt", [file]);
    await waitFor(() => expect(uploads).toHaveLength(1));
    await uploads[0].answer(201, { id: "f9" });

    expect(await screen.findByText("1 file uploaded")).toBeVisible();
    expect(changes()).toEqual(["POST /collections/home/things"]);

    await user.click(await button("Undo"));
    await waitFor(() => expect(changes().at(-1)).toBe("DELETE /files/f9"));

    fireEvent.change(screen.getByLabelText("Files from this device"), {
        target: { files: [new File(["x"], "photo.jpg")] },
    });
    await waitFor(() => expect(uploads).toHaveLength(2));
});

test("a copied table is a text, also when a picture comes with it", async () => {
    const uploads = fakeUploads();
    open();

    paste("Hotel\t100", [new File(["x"], "image.png")]);

    expect(await screen.findByText("Note saved:")).toBeVisible();
    expect(uploads).toHaveLength(0);
});
