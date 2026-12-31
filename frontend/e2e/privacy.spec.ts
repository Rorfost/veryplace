import { expect, test } from "@playwright/test";
import { logInAsNewUser, logInAsSharedUser } from "./users";

test("nobody else can open a private note", async ({ page, browser }) => {
    await logInAsNewUser(page);
    await page.goto("/notes");
    await page.getByRole("textbox", { name: "Title" }).fill("Only for me");
    await expect(page.getByText("Saved", { exact: true })).toBeVisible();
    await expect(page).toHaveURL(/\/notes\/.+/);

    const visitor = await browser.newPage();
    await visitor.goto(page.url());
    await expect(visitor).toHaveURL(/\/login/);

    const other = await browser.newPage();
    await logInAsSharedUser(other);
    await other.goto(page.url());
    await expect(other.getByRole("main")).toBeVisible();
    await expect(other.getByText("Only for me")).toHaveCount(0);
});
