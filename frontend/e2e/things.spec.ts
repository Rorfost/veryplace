import { expect, test } from "@playwright/test";
import { logInAsNewUser } from "./users";

test("a note saves by itself, and comes back from the trash", async ({
    page,
}) => {
    await logInAsNewUser(page);

    await page.goto("/notes");
    await page.getByRole("textbox", { name: "Title" }).fill("Trip to Goa");
    await page
        .getByRole("textbox", { name: "Text of the note" })
        .fill("The hotel is called SeaBreeze");
    await expect(page.getByText("Saved", { exact: true })).toBeVisible();

    await page.reload();
    await expect(
        page.getByRole("textbox", { name: "Text of the note" }),
    ).toHaveText("The hotel is called SeaBreeze");

    await page.goto("/search");
    await page
        .getByRole("searchbox", { name: "Search everything you have" })
        .fill("seabr");
    await page.getByRole("link", { name: /Trip to Goa/ }).click();
    await expect(page).toHaveURL(/\/notes\//);

    await page.getByRole("button", { name: "More", exact: true }).click();
    await page.getByRole("menuitem", { name: "Delete" }).click();
    await expect(page.getByText("Note deleted")).toBeVisible();

    await page.goto("/trash");
    await page.getByRole("button", { name: "Restore Trip to Goa" }).click();
    await expect(page.getByText("Note restored")).toBeVisible();
});

test("a task is done, and a bookmark is saved", async ({ page }) => {
    await logInAsNewUser(page);

    await page.goto("/tasks");
    await page.getByLabel("Add a task").first().fill("Renew passport");
    await page.keyboard.press("Enter");
    await page.getByRole("checkbox", { name: /Renew passport/ }).click();
    await expect(page.getByText(/done/i).first()).toBeVisible();

    await page.goto("/bookmarks");
    await page.getByPlaceholder("Paste a web address").fill("example.com");
    await page.keyboard.press("Enter");
    await expect(page.getByRole("link", { name: /example/i })).toBeVisible();
});
