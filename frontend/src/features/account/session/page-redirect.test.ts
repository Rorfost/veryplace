import { readdirSync } from "node:fs";
import { NextRequest } from "next/server";
import { beforeEach, expect, test, vi } from "vitest";
import { usualAccount } from "@/test/asha";
import { findLogin } from "./login-state";
import { findRedirect, PRIVATE_PAGES } from "./page-redirect";

vi.mock("./login-state", async (importOriginal) => ({
    ...(await importOriginal<typeof import("./login-state")>()),
    findLogin: vi.fn(),
}));

const account = {
    id: "1",
    name: "Asha",
    email: "asha@example.com",
    username: "asha",
    hasPassword: true,
    ...usualAccount,
};

beforeEach(() => void vi.mocked(findLogin).mockReset());

function open(page: string, cookie = "") {
    return findRedirect(
        new NextRequest(`https://veryplace.example${page}`, {
            headers: { cookie },
        }),
    );
}

test("a visitor who opens a private page goes to the login page", async () => {
    expect(await open("/dashboard")).toBe("/login");
    expect(await open("/dashboard/new?tag=a%26b")).toBe(
        "/login?next=%2Fdashboard%2Fnew%3Ftag%3Da%2526b",
    );
    expect(findLogin).not.toHaveBeenCalled();
});

test("with a login cookie, the private page itself checks the login", async () => {
    expect(await open("/dashboard", "__Host-session=abc")).toBeUndefined();
    expect(findLogin).not.toHaveBeenCalled();
});

test("an old login on a page with a code in its link goes to the login page at once", async () => {
    // Only a redirect of the proxy keeps the part after "#" in the browser.
    vi.mocked(findLogin).mockResolvedValue({ status: "logged out" });

    expect(await open("/confirm-new-email", "__Host-session=abc")).toBe(
        "/login?next=%2Fconfirm-new-email",
    );
    expect(findLogin).toHaveBeenCalledWith("abc");
});

test.each([{ status: "logged in", account }, { status: "unknown" }] as const)(
    "a page with a code in its link opens for the user ($status)",
    async (login) => {
        vi.mocked(findLogin).mockResolvedValue(login);

        expect(
            await open("/confirm-new-email", "__Host-session=abc"),
        ).toBeUndefined();
    },
);

test.each([
    ["/login", "/dashboard"],
    ["/signup", "/dashboard"],
    ["/login?next=%2Fnotes%3Ftag%3Da", "/notes?tag=a"],
    ["/login?next=https%3A%2F%2Fanother.example", "/dashboard"],
    ["/login?next=%2Fnotes&next=%2Ftasks", "/dashboard"],
])("a user who is logged in skips %s", async (page, nextPage) => {
    vi.mocked(findLogin).mockResolvedValue({ status: "logged in", account });

    expect(await open(page, "__Host-session=abc")).toBe(nextPage);
    expect(findLogin).toHaveBeenCalledWith("abc");
});

test.each(["logged out", "unknown"] as const)(
    "everyone else sees the login page (%s)",
    async (status) => {
        vi.mocked(findLogin).mockResolvedValue({ status });

        expect(
            await open("/login?next=%2Fnotes", "__Host-session=abc"),
        ).toBeUndefined();
    },
);

test("a user who is logged in shares on the page with all options", async () => {
    vi.mocked(findLogin).mockResolvedValue({ status: "logged in", account });
    expect(await open("/share", "__Host-session=abc")).toBe("/links");

    vi.mocked(findLogin).mockResolvedValue({ status: "logged out" });
    expect(await open("/share", "__Host-session=abc")).toBeUndefined();
    expect(await open("/share")).toBeUndefined();
});

test("a user who is logged in gets a new password in the settings, only for the own email", async () => {
    vi.mocked(findLogin).mockResolvedValue({ status: "logged in", account });
    expect(await open("/forgot-password", "__Host-session=abc")).toBe(
        "/settings#password",
    );

    vi.mocked(findLogin).mockResolvedValue({ status: "logged out" });
    expect(
        await open("/forgot-password", "__Host-session=abc"),
    ).toBeUndefined();
    expect(await open("/forgot-password")).toBeUndefined();
});

test.each(["/", "/confirm-email", "/reset-password", "/dashboards", "/x"])(
    "%s opens for everyone",
    async (page) => {
        expect(await open(page)).toBeUndefined();
        expect(await open(page, "__Host-session=abc")).toBeUndefined();
        expect(findLogin).not.toHaveBeenCalled();
    },
);

test("the list has every page that needs a login", () => {
    const folders = readdirSync("src/app/(app)", { withFileTypes: true })
        .filter((entry) => entry.isDirectory())
        .map((folder) => `/${folder.name}`);

    expect(PRIVATE_PAGES.toSorted()).toEqual(folders.toSorted());
});
