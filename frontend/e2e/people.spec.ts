import { type Browser, expect, type Page, test } from "@playwright/test";
import { logInAsNewUser, newUser, PASSWORD } from "./users";

// Two people take turns, so each journey is about twice as long as the others.
test.describe.configure({ timeout: 120_000 });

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

test("a friend adds things, and the owner sees and undoes it", async ({
    page,
    browser,
}) => {
    const friendPage = await newPage(browser);
    await logInAsNewUser(page);
    const friend = await logInAsNewUser(friendPage);
    await makeCollection(page);
    await openShareWindow(page);
    await addPerson(page, `@${friend.username}`, true);
    await expect(
        page.getByText(`@${friend.username} can open this now`),
    ).toBeVisible();

    // The friend adds a thing, and takes out the one of the owner
    await friendPage.goto("/shared");
    await friendPage.getByRole("link", { name: "Trip to Goa" }).click();
    await expect(
        friendPage.getByText(/^What you add belongs to/),
    ).toBeVisible();
    const box = friendPage.getByRole("textbox", {
        name: "Paste, type or drop anything",
    });
    await box.fill("Rent a scooter");
    await box.press("Enter");
    await expect(friendPage.getByText("Added by you")).toBeVisible();
    await friendPage
        .getByRole("button", { name: "More for Beach first" })
        .click();
    await friendPage
        .getByRole("menuitem", { name: "Take out of this collection" })
        .click();
    // The page before this one is still there, but hidden, and also says "1 thing".
    await expect(
        friendPage
            .getByText("1 thing", { exact: true })
            .filter({ visible: true }),
    ).toBeVisible();

    // The owner sees both, and brings the note back
    await page.reload();
    await expect(page.getByText("Added by Asha")).toBeVisible();
    await page.getByRole("button", { name: "More", exact: true }).click();
    await page.getByRole("menuitem", { name: "People and history" }).click();
    await expect(page.getByText("took out Beach first")).toBeVisible();
    await page.getByRole("button", { name: "Put back" }).click();
    await expect(page.getByRole("button", { name: "Put back" })).toBeHidden();

    // And removes the friend with everything that came from this person
    await page.getByRole("button", { name: /: Can edit$/ }).click();
    await page.getByRole("menuitem", { name: "Remove" }).click();
    await page
        .getByRole("checkbox", { name: /^Also delete the 1 thing/ })
        .click();
    await page
        .getByRole("dialog")
        .getByRole("button", { name: /^Remove/ })
        .click();
    await expect(page.getByText("1 thing went to your trash.")).toBeVisible();
    await page.getByRole("link", { name: "Trip to Goa" }).click();
    // The history before this page has the same link two times.
    await expect(
        page.getByRole("button", { name: "More for Beach first" }),
    ).toBeVisible();
    await expect(page.getByText("Rent a scooter")).toBeHidden();

    await friendPage.reload();
    await expect(
        friendPage.getByText("This collection does not exist"),
    ).toBeVisible();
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

/** Opens the share window and makes a link. Returns where it goes. */
async function makeLink(page: Page) {
    await openShareWindow(page);
    await page.getByRole("button", { name: "Create link" }).click();
    // The form for a new link shows the start of the address too.
    await expect(page.getByRole("button", { name: "Copy link" })).toBeVisible();
    const address = await page
        .getByRole("dialog")
        .getByText(/\/s\//)
        .first()
        .innerText();

    return new URL(address.replace(/^.*?\//, "/"), page.url()).href;
}

test("a visitor saves a copy, and it is there after the login", async ({
    page,
    browser,
}) => {
    const friendPage = await newPage(browser);
    const friend = await logInAsNewUser(friendPage);
    await friendPage.context().clearCookies();

    await logInAsNewUser(page);
    await makeCollection(page);
    const address = await makeLink(page);

    await friendPage.goto(address);
    await friendPage
        .getByRole("button", { name: "Save to my VeryPlace", exact: true })
        .click();
    await friendPage
        .getByRole("dialog")
        .getByRole("link", { name: "Log in" })
        .click();
    await friendPage.getByRole("textbox", { name: "Email" }).fill(friend.email);
    await friendPage.getByLabel("Password", { exact: true }).fill(PASSWORD);
    await friendPage.getByRole("button", { name: "Log in" }).click();

    await expect(
        friendPage.getByRole("heading", { name: "Saved: Trip to Goa" }),
    ).toBeVisible();
    await friendPage.getByRole("link", { name: "Open it" }).click();
    await expect(friendPage).toHaveURL(/\/collections\//);
    await expect(
        friendPage.getByRole("link", { name: "Beach first" }),
    ).toBeVisible();

    // The copy is private and belongs to the friend.
    await expect(
        friendPage.getByRole("button", { name: "Share", exact: true }),
    ).toBeVisible();

    await page.getByRole("switch", { name: "People can save a copy" }).click();
    await expect(
        page.getByRole("switch", { name: "People can save a copy" }),
    ).not.toBeChecked();
    await friendPage.goto(address);
    await expect(friendPage.getByText("Beach first")).toBeVisible();
    await expect(
        friendPage.getByRole("button", { name: /to my VeryPlace$/ }),
    ).toHaveCount(0);
});

test("a person with the link logs in to edit", async ({ page, browser }) => {
    const friendPage = await newPage(browser);
    const friend = await logInAsNewUser(friendPage);
    await friendPage.context().clearCookies();

    await logInAsNewUser(page);
    await makeCollection(page);
    const address = await makeLink(page);
    await page
        .getByRole("switch", { name: "People with the link can edit" })
        .click();
    await expect(
        page.getByRole("switch", { name: "People with the link can edit" }),
    ).toBeChecked();

    await friendPage.goto(address);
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

test("a person reports what somebody shares, and the owner hears nothing", async ({
    page,
    browser,
}) => {
    const friendPage = await newPage(browser);
    await logInAsNewUser(page);
    const friend = await logInAsNewUser(friendPage);
    await makeCollection(page);
    await openShareWindow(page);
    await addPerson(page, `@${friend.username}`);
    await expect(
        page.getByText(`@${friend.username} can open this now`),
    ).toBeVisible();

    await friendPage.goto("/shared");
    await friendPage.getByRole("link", { name: "Trip to Goa" }).click();
    await friendPage
        .getByRole("button", { name: "Report this collection" })
        .click();
    await friendPage.getByRole("radio", { name: "Spam" }).click();
    await friendPage.getByRole("button", { name: "Send report" }).click();
    await expect(friendPage.getByText("Write what is wrong.")).toBeVisible();
    await friendPage.getByLabel("Details").fill("It has only advertising.");
    await friendPage.getByRole("button", { name: "Send report" }).click();
    await expect(friendPage.getByText("Your report has arrived")).toBeVisible();

    // A report alone closes nothing. Before the owner leaves, the page says who loses something.
    await friendPage.reload();
    await expect(friendPage.getByText(/You can view it\./)).toBeVisible();
    await page.goto("/settings/delete-account");
    await expect(
        page.getByRole("heading", { name: "It ends for 1 other person too" }),
    ).toBeVisible();
});
