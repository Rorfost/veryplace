import { expect, test } from "@playwright/test";
import { logInAsNewUser, logInAsSharedUser } from "./users";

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

test("an old version of a note comes back", async ({ page }) => {
    const plan = "Take the early train, and meet at the station. ".repeat(6);
    await logInAsSharedUser(page);

    await page.goto("/notes");
    const text = page.getByRole("textbox", { name: "Text of the note" });
    const saved = page.getByText("Saved", { exact: true });
    await text.fill(plan);
    await expect(saved).toBeVisible();

    await text.fill("Gone by mistake");
    await expect(saved).toBeHidden();
    await expect(saved).toBeVisible();

    await page.getByRole("button", { name: "More", exact: true }).click();
    await page.getByRole("menuitem", { name: "Old versions" }).click();
    await expect(
        page.getByRole("region", { name: "Text of the old version" }),
    ).toContainText("Take the early train");
    await page.getByRole("button", { name: "Bring back" }).click();

    await expect(page.getByText("The old version is back")).toBeVisible();
    await expect(text).toContainText("Take the early train");
});

test("a task is done, and a bookmark is saved", async ({ page }) => {
    await logInAsSharedUser(page);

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
