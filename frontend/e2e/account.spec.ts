import { expect, test } from "@playwright/test";
import { linkFromEmail } from "./mailbox";
import { logIn, logInAsNewUser, logOut, newUser, PASSWORD } from "./users";

test("sign up, confirm the email, choose a username and log out", async ({
    page,
}) => {
    const user = newUser();

    await page.goto("/");
    await page.getByRole("link", { name: "Get started" }).first().click();
    await page.waitForURL("/signup");
    await page.getByRole("textbox", { name: "Name" }).fill(user.name);
    await page.getByRole("textbox", { name: "Email" }).fill(user.email);
    await page.getByLabel("Password", { exact: true }).fill(PASSWORD);
    await page.getByRole("button", { name: "Create account" }).click();
    await expect(page.getByText(user.email)).toBeVisible();

    await page.goto(await linkFromEmail(page.request, user.email, /confirm/i));
    await page.getByLabel("Password", { exact: true }).fill(PASSWORD);
    await page.getByRole("button", { name: /confirm/i }).click();
    await expect(page.getByText("Your email is confirmed")).toBeVisible();

    await logIn(page, user.email);
    await page.getByLabel("Username").fill(user.username);
    await page.getByRole("button", { name: "Use this username" }).click();
    await page.waitForURL("/dashboard");

    await logOut(page, user);
    await page.goto("/dashboard");
    await expect(page).toHaveURL(/\/login/);
});

test("a forgotten password", async ({ page }) => {
    const user = await logInAsNewUser(page);
    const newPassword = "another long password 7";

    // Someone who is logged in cannot type another email. The settings know the right one.
    await page.goto("/forgot-password");
    await page.waitForURL("/settings#password");
    await logOut(page, user);

    await page.getByRole("link", { name: /forgot/i }).click();
    await page.waitForURL("/forgot-password");
    await page.getByRole("textbox", { name: "Email" }).fill(user.email);
    await page.getByRole("button", { name: /send/i }).click();
    await expect(page.getByText(user.email)).toBeVisible();

    await page.goto(await linkFromEmail(page.request, user.email, /password/i));
    await page.getByLabel("New password").fill(newPassword);
    await page
        .getByRole("button", { name: /password/i })
        .last()
        .click();
    await expect(page.getByText("Your password is changed")).toBeVisible();

    await logIn(page, user.email);
    await expect(page.getByText("The email or password is not")).toBeVisible();

    await logIn(page, user.email, newPassword);
    await page.waitForURL("/dashboard");
});

test("delete the account and come back", async ({ page }) => {
    const user = await logInAsNewUser(page);

    await page.goto("/settings");
    await page.getByRole("link", { name: "Delete my account" }).click();
    await page.getByLabel("Current password").fill(PASSWORD);
    await page.getByRole("button", { name: "Delete my account" }).click();
    await expect(page.getByText("Your account is deleted")).toBeVisible();

    await logIn(page, user.email);
    await expect(page.getByText("This account was deleted")).toBeVisible();

    await page.goto(await linkFromEmail(page.request, user.email, /deleted/i));
    await page.getByRole("button", { name: /restore/i }).click();
    await expect(page.getByText("Your account is back")).toBeVisible();

    await logIn(page, user.email);
    await page.waitForURL("/dashboard");
});
