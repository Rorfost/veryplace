import { expect, type Page, test } from "@playwright/test";
import { logInAsNewUser } from "./users";

const names = (page: Page) =>
    page
        .getByRole("button", { name: /^More for/ })
        .evaluateAll((buttons) =>
            buttons.map((button) =>
                button.getAttribute("aria-label")!.replace("More for ", ""),
            ),
        );

test("puts different things into one collection, and orders them", async ({
    page,
}) => {
    await logInAsNewUser(page);

    // Make a collection
    await page.goto("/collections");
    await page.getByRole("button", { name: "New collection" }).click();
    await page.getByRole("textbox", { name: "Name" }).fill("Trip to Goa");
    await page.getByRole("button", { name: "Create collection" }).click();
    await expect(
        page.getByRole("heading", { name: "Trip to Goa" }),
    ).toBeVisible();

    // A new note goes into it by itself
    await page.getByRole("button", { name: "Add", exact: true }).click();
    await page.getByRole("menuitem", { name: "New note" }).click();
    await page.getByRole("textbox", { name: "Title" }).fill("Plan");
    await expect(page.getByText("Saved", { exact: true })).toBeVisible();
    await expect(
        page.getByRole("button", { name: "Collections: Trip to Goa" }),
    ).toBeVisible();
    await page.getByRole("link", { name: "Trip to Goa" }).first().click();

    // So does a task, and something that is already there
    await page.getByRole("button", { name: "Add", exact: true }).click();
    await page.getByRole("menuitem", { name: "New task" }).click();
    await page
        .getByRole("dialog")
        .getByRole("textbox")
        .first()
        .fill("Book the hotel");
    await page.keyboard.press("Enter");
    await expect.poll(() => names(page)).toEqual(["Plan", "Book the hotel"]);

    // Move the task to the top with the mouse
    const handle = page.getByRole("button", { name: /^Move Book the hotel/ });
    await handle.hover();
    const { x, y, width, height } = (await handle.boundingBox())!;
    await page.mouse.move(x + width / 2, y + height / 2);
    await page.mouse.down();
    await page.mouse.move(x + width / 2, y - 80, { steps: 15 });
    await page.mouse.up();
    await expect.poll(() => names(page)).toEqual(["Book the hotel", "Plan"]);

    await page.reload();
    await expect.poll(() => names(page)).toEqual(["Book the hotel", "Plan"]);

    // The box makes a bookmark from an address, and a note from words
    const box = page.getByRole("textbox", {
        name: "Paste, type or drop anything",
    });
    await box.fill("example.com");
    await box.press("Enter");
    await expect(page.getByText("Bookmark saved:")).toBeVisible();
    await box.fill("Call Ravi");
    await box.press("Enter");
    await page.getByRole("button", { name: "Make it a task" }).click();
    await expect(page.getByText("Task saved:")).toBeVisible();
    await expect.poll(async () => (await names(page)).length).toBe(4);

    // The list of notes shows only the ones in this collection
    await page.goto("/notes");
    await page
        .getByRole("combobox", { name: "Show collection: All collections" })
        .click();
    await page.getByRole("option", { name: "Trip to Goa" }).click();
    await expect(page.getByRole("link", { name: /^Plan/ })).toBeVisible();
    await page
        .getByRole("link", { name: "Trip to Goa", exact: true })
        .first()
        .click();

    // Deleting it keeps the things
    await page.getByRole("button", { name: "More", exact: true }).click();
    await page.getByRole("menuitem", { name: "Delete collection" }).click();
    await expect(page.getByText("Collection deleted")).toBeVisible();
    await page.goto("/tasks");
    await expect(page.getByText("Book the hotel")).toBeVisible();
});
