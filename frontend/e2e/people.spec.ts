import { type Browser, expect, type Page, test } from "@playwright/test";
import { logInAsNewUser, newUser, PASSWORD } from "./users";

const newPage = async (browser: Browser) =>
    (await browser.newContext()).newPage();

/** "Trip to Goa" with one note in it. */
async function makeCollection(page: Page) {
    await page.goto("/collections");
    await page.getByRole("button", { name: "New collection" }).click();
    await page.getByRole("textbox", { name: "Name" }).fill("Trip to Goa");
    await page.getByRole("button", { name: "Create collection" }).click();

    const box = page.getByRole("textbox", {
        name: "Paste, type or drop anything",
    });
    await box.fill("Beach first");
    await box.press("Enter");
    await expect(page.getByText("Note saved:")).toBeVisible();
}

/** The button says "Shared" as soon as somebody else can open it. */
const openShareWindow = (page: Page) =>
    page.getByRole("button", { name: /^Shared?$/ }).click();

async function addPerson(page: Page, person: string, canEdit = false) {
    await page.getByLabel("Username or email").fill(person);

    if (canEdit) {
        await page
            .getByRole("button", { name: "New person: Can view" })
            .click();
        await page.getByRole("menuitemcheckbox", { name: "Can edit" }).click();
    }

    await page
        .getByRole("dialog")
        .getByRole("button", { name: "Add", exact: true })
        .click();
}

test("two people use one collection, until the owner ends it", async ({
    page,
    browser,
}) => {
    const friendPage = await newPage(browser);
    const owner = await logInAsNewUser(page);
    const friend = await logInAsNewUser(friendPage);

    await makeCollection(page);
    await openShareWindow(page);
    await addPerson(page, `@${friend.username}`, true);
    await expect(
        page.getByText(`@${friend.username} can open this now`),
    ).toBeVisible();

    // The friend finds it, and changes the note
    await friendPage.goto("/shared");
    const collection = friendPage.getByRole("link", { name: "Trip to Goa" });
    await expect(friendPage.getByText("New", { exact: true })).toBeVisible();
    await collection.click();
    await expect(
        friendPage.getByText(`(@${owner.username}). You can edit it.`),
    ).toBeVisible();
    await expect(
        friendPage.getByRole("button", { name: "Share", exact: true }),
    ).toBeHidden();

    await friendPage.getByRole("link", { name: /Beach first/ }).click();
    const text = friendPage.getByRole("textbox", { name: "Text of the note" });
    await text.fill("Beach first, then the market");
    await expect(friendPage.getByText("Saved", { exact: true })).toBeVisible();

    // The owner reads it, and closes everything with one click
    await page.reload();
    await expect(page.getByText(/then the market/).first()).toBeVisible();
    await page.goto("/shared/by-me");
    await expect(page.getByText("1 person", { exact: true })).toBeVisible();
    await page.getByRole("button", { name: "Close: Trip to Goa" }).click();
    await expect(page.getByText("Closed for others")).toBeVisible();

    await friendPage.goto("/shared");
    await expect(
        friendPage.getByText(/Nobody shares something with you yet/),
    ).toBeVisible();
    await friendPage.goBack();
    await friendPage.reload();
    await expect(
        friendPage.getByText("This note does not exist"),
    ).toBeVisible();

    // And opens it again
    await page.getByRole("button", { name: "Open again: Trip to Goa" }).click();
    await expect(page.getByText("1 person", { exact: true })).toBeVisible();
    await friendPage.goto("/shared");
    await expect(collection).toBeVisible();
});

test("somebody without an account comes with an invitation", async ({
    page,
    browser,
}) => {
    const friend = newUser();
    await logInAsNewUser(page);
    await makeCollection(page);
    await openShareWindow(page);
    await addPerson(page, friend.email);
    await expect(page.getByText("Invited", { exact: true })).toBeVisible();

    const friendPage = await newPage(browser);
    await logInAsNewUser(friendPage, friend);
    await friendPage.goto("/shared");
    await friendPage.getByRole("link", { name: "Trip to Goa" }).click();
    await expect(friendPage.getByText(/You can view it\./)).toBeVisible();
    await expect(
        friendPage.getByRole("button", { name: /^More for/ }),
    ).toBeHidden();

    // Only now the owner sees who it is
    await page.reload();
    await openShareWindow(page);
    await expect(page.getByText(`@${friend.username}`)).toBeVisible();
    await expect(page.getByText(friend.email)).toBeHidden();
});

test("a person with the link logs in to edit", async ({ page, browser }) => {
    const friendPage = await newPage(browser);
    const friend = await logInAsNewUser(friendPage);
    await friendPage.context().clearCookies();

    await logInAsNewUser(page);
    await makeCollection(page);
    await openShareWindow(page);
    await page.getByRole("button", { name: "Create link" }).click();
    await page
        .getByRole("switch", { name: "People with the link can edit" })
        .click();
    await expect(
        page.getByRole("switch", { name: "People with the link can edit" }),
    ).toBeChecked();
    const address = await page
        .getByRole("dialog")
        .getByText(/\/s\//)
        .first()
        .innerText();

    await friendPage.goto(
        new URL(address.replace(/^.*?\//, "/"), page.url()).href,
    );
    await friendPage.getByRole("link", { name: "Edit" }).click();
    await friendPage.getByRole("textbox", { name: "Email" }).fill(friend.email);
    await friendPage.getByLabel("Password", { exact: true }).fill(PASSWORD);
    await friendPage.getByRole("button", { name: "Log in" }).click();

    await expect(friendPage).toHaveURL(/\/collections\//);
    await expect(friendPage.getByText(/You can edit it\./)).toBeVisible();

    await page.reload();
    await openShareWindow(page);
    await expect(
        page.getByText(`@${friend.username}, came with the link`),
    ).toBeVisible();
});
