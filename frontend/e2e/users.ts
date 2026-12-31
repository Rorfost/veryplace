import { expect, type Page } from "@playwright/test";
import { linkFromEmail } from "./mailbox";

export const PASSWORD = "a long test password 42";

export type User = { name: string; username: string; email: string };

/** Nobody has this name yet, also when the tests run many times. */
export function newUser(): User {
    const username = `e2e_${crypto.randomUUID().replaceAll("-", "").slice(0, 16)}`;

    return { name: "Asha Rao", username, email: `${username}@example.com` };
}

/** Makes a user without the pages, for a journey that is about something else. */
export async function logInAsNewUser(page: Page, user = newUser()) {
    await page.request.get("/api/v1/csrf-token");
    await change(page, "POST", "/auth/signup", {
        name: user.name,
        email: user.email,
        password: PASSWORD,
    });

    const link = await linkFromEmail(page.request, user.email, /confirm/i);

    await change(page, "POST", "/auth/verify-email", {
        token: link.split("#")[1].replace(/^token=/, ""),
        password: PASSWORD,
    });
    await change(page, "POST", "/auth/login", {
        email: user.email,
        password: PASSWORD,
    });
    await page.request.get("/api/v1/csrf-token");
    await change(page, "PATCH", "/accounts/me/username", {
        username: user.username,
    });

    return user;
}

type Cookies = Awaited<ReturnType<ReturnType<Page["context"]>["cookies"]>>;

let sharedLogin: Cookies | undefined;

/**
 * For a journey that does not mind what is already in the account. The journeys of one worker share
 * this user, because one address can sign up only 30 times in an hour. After a failure, Playwright
 * starts a new worker, so the next try has a new user.
 */
export async function logInAsSharedUser(page: Page) {
    if (sharedLogin) {
        await page.context().addCookies(sharedLogin);
        return;
    }

    await logInAsNewUser(page);
    sharedLogin = await page.context().cookies();
}

export async function logIn(page: Page, email: string, password = PASSWORD) {
    await page.goto("/login");
    await page.getByRole("textbox", { name: "Email" }).fill(email);
    await page.getByLabel("Password", { exact: true }).fill(password);
    await page.getByRole("button", { name: "Log in" }).click();
}

export async function logOut(page: Page, user: User) {
    await page.getByRole("button", { name: user.name }).click();
    await page.getByRole("menuitem", { name: "Log out" }).click();
    await page.waitForURL("/login");
}

async function change(
    page: Page,
    method: "POST" | "PATCH",
    path: string,
    data: object,
) {
    const cookies = await page.context().cookies();
    const token = cookies.find(({ name }) => name === "XSRF-TOKEN")?.value;

    const answer = await page.request.fetch(`/api/v1${path}`, {
        method,
        data,
        headers: { "X-XSRF-TOKEN": token ?? "" },
    });

    expect(answer.ok(), `${method} ${path}: ${answer.status()}`).toBe(true);
}
