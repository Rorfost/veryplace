import { expect, test, type Page } from "@playwright/test";
import { logInAsNewUser, logInAsSharedUser } from "./users";

/** Copies the new link, like a user who sends it to a friend. */
async function copyLink(page: Page) {
    await page.getByRole("button", { name: "Copy link" }).first().click();

    const { pathname, hash } = new URL(
        await page.evaluate(() => navigator.clipboard.readText()),
    );

    return pathname + hash;
}

test("a short link opens for everybody, until its owner stops it", async ({
    page,
    browser,
}) => {
    await logInAsSharedUser(page);
    const target = "https://example.com/goa";

    await page.goto("/links");
    await page.getByLabel("Long address").fill(target);
    await page.getByRole("button", { name: "Create short link" }).click();
    const link = await copyLink(page);

    const visitor = await browser.newPage();
    // The test needs no other website.
    await visitor.route(target, (route) => route.fulfill({ body: "Goa" }));
    await visitor.goto(link);
    await expect(visitor).toHaveURL(target);

    await page.getByRole("link", { name: link }).click();
    await page.getByRole("button", { name: "Only me" }).click();
    await expect(
        page.getByRole("button", { name: "Share again" }),
    ).toBeVisible();

    await visitor.goto(link);
    await expect(visitor.getByText("This link is turned off")).toBeVisible();
});

test("a secret opens only one time", async ({ page, browser }) => {
    await logInAsSharedUser(page);

    await page.goto("/secrets/new");
    await page.getByLabel("Your secret").fill("mango-lassi-42");
    await page.getByRole("button", { name: "Create secret link" }).click();
    const link = await copyLink(page);

    const visitor = await browser.newPage();
    await visitor.goto(link);
    await visitor.getByRole("button", { name: "Open secret" }).click();
    await expect(visitor.getByText("mango-lassi-42")).toBeVisible();

    const second = await browser.newPage();
    await second.goto(link);
    await expect(
        second.getByText("This secret was already opened"),
    ).toBeVisible();
});

test("a shared text needs its password", async ({ page, browser }) => {
    await logInAsSharedUser(page);

    await page.goto("/texts/new");
    await page
        .getByRole("textbox", { name: "Your text" })
        .fill("Meet at the pier");
    await page.getByRole("button", { name: /options/i }).click();
    await page.getByLabel("Password", { exact: true }).fill("blue-boat");
    await page.getByRole("button", { name: "Share text" }).click();
    const link = await copyLink(page);

    const visitor = await browser.newPage();
    await visitor.goto(link);
    await visitor.getByLabel("Password", { exact: true }).fill("red-boat");
    await visitor.keyboard.press("Enter");
    await expect(
        visitor.getByText("This password is not correct."),
    ).toBeVisible();

    await visitor.getByLabel("Password", { exact: true }).fill("blue-boat");
    await visitor.keyboard.press("Enter");
    await expect(visitor.getByText("Meet at the pier")).toBeVisible();
});

test("a shared note always shows its latest text", async ({
    page,
    browser,
}) => {
    await logInAsSharedUser(page);

    await page.goto("/notes");
    await page.getByRole("textbox", { name: "Title" }).fill("Goa trip");
    await page
        .getByRole("textbox", { name: "Text of the note" })
        .fill("Meet at the pier");
    await page.getByRole("button", { name: "Share", exact: true }).click();
    await page.getByRole("button", { name: "Create link" }).click();
    const link = await copyLink(page);

    const visitor = await browser.newPage();
    await visitor.goto(link);
    await expect(visitor.getByText("Meet at the pier")).toBeVisible();

    await page.getByRole("button", { name: "Close" }).click();
    await page
        .getByRole("textbox", { name: "Text of the note" })
        .fill("Meet at the station");
    await expect(page.getByText("Saved", { exact: true })).toBeVisible();
    await visitor.reload();
    await expect(visitor.getByText("Meet at the station")).toBeVisible();

    // In the trash, nobody can read it.
    await page.getByRole("button", { name: "More", exact: true }).click();
    await page.getByRole("menuitem", { name: "Delete note" }).click();
    await expect(page.getByText("Note deleted")).toBeVisible();
    await visitor.reload();
    await expect(visitor.getByText("Meet at the station")).toBeHidden();
});

test("a bookmark gets one short link", async ({ page }) => {
    await logInAsNewUser(page);

    await page.goto("/bookmarks");
    await page
        .getByRole("textbox", { name: "Address of a website" })
        .fill("example.com/goa");
    await page.keyboard.press("Enter");

    const share = async () => {
        await page.getByRole("button", { name: /^More for/ }).click();
        await page.getByRole("menuitem", { name: "Share" }).click();
    };

    await share();
    await page.getByRole("button", { name: "Create link" }).click();
    const link = await copyLink(page);

    await page.getByRole("button", { name: "Close" }).click();
    await share();
    expect(await copyLink(page)).toBe(link);
});
