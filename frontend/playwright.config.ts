import { defineConfig, devices } from "@playwright/test";

/**
 * Walks through the running app like a user, in a real browser. Start everything first with
 * "make up". See "Journeys in a Real Browser" in docs/SETUP.md.
 */
export default defineConfig({
    testDir: "./e2e",
    // Each journey makes its own users, so they can run at the same time.
    fullyParallel: true,
    workers: 3,
    timeout: 60_000,
    expect: { timeout: 10_000 },
    forbidOnly: Boolean(process.env.CI),
    // The free computers of GitHub are sometimes very slow. A real problem fails two times.
    retries: process.env.CI ? 1 : 0,
    reporter: "list",
    use: {
        baseURL: process.env.E2E_ADDRESS ?? "http://localhost:3000",
        trace: "retain-on-failure",
        permissions: ["clipboard-read", "clipboard-write"],
    },
    projects: [
        {
            name: "chrome",
            // The browser that is installed already, so nobody has to download one.
            use: { ...devices["Desktop Chrome"], channel: "chrome" },
        },
    ],
});
