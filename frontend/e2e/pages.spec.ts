import { expect, test, type Page } from "@playwright/test";
import axe from "axe-core";
import { logInAsNewUser, logInAsSharedUser } from "./users";

declare global {
    interface Window {
        axe: typeof axe;
    }
}

/**
 * How much code a page may load, in kilobytes. A slow phone needs about 1 second for 200 kB. When a
 * page needs more, first look for something that it can load later. See No. 97 in docs/DECISIONS.
 */
const CODE_OF_PUBLIC_PAGES = 470;
const CODE_OF_PRIVATE_PAGES = 640;

const PUBLIC_PAGES = ["/", "/login", "/signup", "/privacy", "/download"];

/** The free space for a page in the browser, on a small laptop, a usual one and a small phone. */
const SCREENS = [
    { width: 1366, height: 600 },
    { width: 1536, height: 703 },
    { width: 360, height: 640 },
];

const PRIVATE_PAGES = [
    "/dashboard",
    "/notes",
    "/tasks",
    "/bookmarks",
    "/files",
    "/links",
    "/texts",
    "/secrets",
    "/search",
    "/trash",
    "/settings",
];

for (const path of PUBLIC_PAGES) {
    test(`${path} is light and works for everybody`, async ({ page }) => {
        await checkPage(page, path, CODE_OF_PUBLIC_PAGES);
    });
}

test("the private pages are light and work for everybody", async ({ page }) => {
    // Opens every page three times.
    test.slow();

    await logInAsNewUser(page);

    for (const path of PRIVATE_PAGES) {
        await test.step(path, () =>
            checkPage(page, path, CODE_OF_PRIVATE_PAGES),
        );
    }
});

test("nobody has to scroll to log in or to sign up", async ({ page }) => {
    for (const path of ["/login", "/signup"]) {
        await page.goto(path);

        for (const screen of SCREENS) {
            await page.setViewportSize(screen);

            await expect
                .poll(() => hiddenPixels(page), `${path}, ${screen.width}`)
                .toBe(0);
        }
    }
});

/** How far a visitor has to scroll to see the end of the page. */
function hiddenPixels(page: Page) {
    return page.evaluate(
        () => document.documentElement.scrollHeight - window.innerHeight,
    );
}

async function checkPage(page: Page, path: string, maxCode: number) {
    expect.soft(await loadedCode(page, path), path).toBeLessThan(maxCode);

    for (const colorScheme of ["light", "dark"] as const) {
        // Without the short animations, because a text that still appears has a weak color.
        await page.emulateMedia({ colorScheme, reducedMotion: "reduce" });
        await page.goto(path, { waitUntil: "networkidle" });

        expect
            .soft(await findProblems(page), `${path}, ${colorScheme}`)
            .toEqual([]);
    }
}

/** In kilobytes, as they come over the network. */
async function loadedCode(page: Page, path: string) {
    const scripts: Promise<number>[] = [];

    page.on("requestfinished", (request) => {
        if (request.resourceType() === "script") {
            scripts.push(
                request
                    .sizes()
                    .then(({ responseBodySize }) => responseBodySize),
            );
        }
    });

    await page.goto(path, { waitUntil: "networkidle" });
    page.removeAllListeners("requestfinished");

    const sizes = await Promise.all(scripts);
    expect(sizes.length, `${path} loads its code`).toBeGreaterThan(0);

    return Math.round(sizes.reduce((sum, size) => sum + size, 0) / 1000);
}

/** Such as a weak color, or a button without a name. It cannot find everything. */
async function findProblems(page: Page) {
    await page.evaluate(axe.source);

    const { violations } = await page.evaluate(() => window.axe.run());

    return violations.map(({ id, nodes }) => `${id}: ${nodes[0].html}`);
}

test("the menu keeps its size when the page after the home page loads again", async ({
    page,
}) => {
    await logInAsSharedUser(page);
    await page.goto("/");
    await page.locator("a[href='/dashboard']").first().click();
    await page.waitForURL("/dashboard");

    const textSize = () =>
        page
            .getByRole("link", { name: "Collections" })
            .first()
            .evaluate((link) => getComputedStyle(link).fontSize);
    const before = await textSize();

    await page.reload();
    expect(await textSize()).toBe(before);
});

test("the installed app starts with the logo and goes on by itself", async ({
    page,
}) => {
    await logInAsSharedUser(page);
    await page.goto("/privacy");
    await page.goto("/open");
    await page.waitForURL("/dashboard");

    // The Back button does not stop at the page with the logo
    await page.goBack();
    await expect(page).toHaveURL("/privacy");
});
