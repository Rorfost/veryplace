import { expect, test } from "@playwright/test";
import { logInAsNewUser } from "./users";

test("developer mode is hidden until somebody finds it", async ({ page }) => {
    await logInAsNewUser(page);

    const hidden = await page.goto("/developers/start");
    expect(hidden?.status()).toBe(404);

    await page.goto("/developers");
    await page.getByRole("link", { name: "Look for it" }).click();
    const version = page.getByRole("button", { name: /^Version/ });
    await expect(version).toBeInViewport();

    for (let tap = 0; tap < 7; tap++) {
        await version.click();
    }

    await page.getByRole("link", { name: "Open developer mode" }).click();
    await page.getByRole("switch", { name: "Show the requests" }).click();
    await expect(
        page.getByRole("complementary", { name: "X-ray" }),
    ).toBeVisible();

    // A fresh visit, because the server and the browser both make this page.
    await page.goto("/developers/api/tags");
    await page.getByText("Try it with my account").first().click();
    await page.getByRole("button", { name: "Send the request" }).click();
    await expect(page.getByText(/^Status 200, after/)).toBeVisible();

    await page.goto("/settings");
    await page.getByRole("button", { name: "Turn it off" }).click();
    await expect(version).toBeVisible();

    const hiddenAgain = await page.goto("/developers/start");
    expect(hiddenAgain?.status()).toBe(404);
});
