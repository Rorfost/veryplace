import { expect, test } from "@playwright/test";
import { logInAsNewUser, newUser } from "./users";

// Two people take turns, so the journey is about twice as long as the others.
test.describe.configure({ timeout: 120_000 });

test("somebody publishes a collection, and others find, follow, thank and comment", async ({
    page,
    browser,
}) => {
    const readerPage = await (await browser.newContext()).newPage();
    const author = await logInAsNewUser(page);
    const reader = await logInAsNewUser(readerPage, {
        ...newUser(),
        name: "Ben Lee",
    });
    // The name is new in every run, so the search finds only this one.
    const name = `Quiet cafes ${author.username.slice(-8)}`;

    // It needs a public profile and a link first
    await page.goto("/collections");
    await page.getByRole("button", { name: "New collection" }).click();
    await page.getByRole("textbox", { name: "Name" }).fill(name);
    await page.getByRole("button", { name: "Create collection" }).click();
    const box = page.getByRole("textbox", {
        name: "Paste, type or drop anything",
    });
    await box.fill("The one at the river");
    await box.press("Enter");
    await expect(page.getByText("Note saved:")).toBeVisible();
    const collection = page.url();

    await page.goto("/profile");
    const isPublic = page.getByRole("radio", { name: "Public" });
    // It looks checked before it is saved, and leaving the page too early would stop that.
    const saved = page.waitForResponse(
        (answer) => answer.request().method() !== "GET" && answer.ok(),
    );
    await isPublic.click();
    await saved;
    await expect(isPublic).toBeChecked();

    await page.goto(collection);
    await page.getByRole("button", { name: "Share", exact: true }).click();
    await page.getByRole("button", { name: "Create link" }).click();
    await page.getByRole("switch", { name: "Public on Discover" }).click();
    await expect(page.getByText(/So far: 0 thank yous/)).toBeVisible();

    // And the owner invites the reader
    await page.getByLabel("Username or email").fill(`@${reader.username}`);
    await page
        .getByRole("dialog")
        .getByRole("button", { name: "Add", exact: true })
        .click();
    await expect(
        page.getByText(`@${reader.username} can open this now`),
    ).toBeVisible();
    await page.getByRole("button", { name: "Close" }).click();

    // The reader finds it with the search, and then the page of the author
    await readerPage.goto("/discover");
    await readerPage.getByRole("searchbox").fill(name);
    await expect(readerPage.getByRole("link", { name })).toBeVisible();
    await readerPage
        .getByRole("button", { name: `Thank you for “${name}”` })
        .click();
    await expect(
        readerPage.getByRole("button", { name: `Thank you for “${name}”, 1` }),
    ).toHaveAttribute("aria-pressed", "true");
    await readerPage.goto(`/u/${author.username}`);
    await readerPage
        .getByRole("button", { name: `Follow ${author.name}` })
        .click();
    await expect(readerPage.getByText("1 follower")).toBeVisible();

    // What the followed person publishes is in an own tab
    await readerPage.goto("/discover?show=following");
    await expect(readerPage.getByRole("link", { name })).toBeVisible();

    // Both talk below the collection
    await readerPage.goto(collection);
    const comment = readerPage.getByRole("textbox", {
        name: "Write a comment",
    });
    await comment.fill("Is there a garden?");
    await comment.press("Enter");
    await expect(readerPage.getByText("Is there a garden?")).toBeVisible();
    await page.reload();
    await expect(page.getByText("Is there a garden?")).toBeVisible();

    // The author sees the follower by name
    await page.goto("/profile/followers");
    await expect(page.getByText("Ben Lee")).toBeVisible();
});

test("one step back leaves the home page, also after many taps in its menu", async ({
    page,
}) => {
    await page.goto("/discover");
    await page.goto("/");

    const menu = page.getByRole("banner").getByRole("link");

    for (const name of await menu.allInnerTexts()) {
        const link = menu.filter({ hasText: name }).first();

        if ((await link.getAttribute("href"))?.startsWith("/#")) {
            await link.click();
            await expect(page).toHaveURL(/#/);
        }
    }

    await page.goBack();
    await expect(page).toHaveURL(/\/discover$/);
});
