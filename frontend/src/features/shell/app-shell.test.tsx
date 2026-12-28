import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { usePathname } from "next/navigation";
import { beforeEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { LoginWatcher } from "@/features/account/session/login-watcher";
import { PRIVATE_PAGES } from "@/features/account/session/page-redirect";
import { openFreshPage } from "@/lib/fresh-page";
import { usualAccount } from "@/test/asha";
import { fakeBackend } from "@/test/fake-backend";
import { AppShell } from "./app-shell";
import { menuPages, trashPage, userPages } from "./menu-pages";

vi.mock("next/navigation", () => ({ usePathname: vi.fn() }));
vi.mock("@/lib/fresh-page");

beforeEach(() => void vi.mocked(openFreshPage).mockReset());

function appOn(address: string, isAdmin = false) {
    vi.mocked(usePathname).mockReturnValue(address);

    return (
        <LoginWatcher
            account={{
                id: "1",
                name: "asha Rao",
                email: "asha@example.com",
                username: "asha",
                hasPassword: true,
                ...usualAccount,
                isAdmin,
            }}
        >
            <AppShell>
                <h1>My page</h1>
            </AppShell>
        </LoginWatcher>
    );
}

function openApp(address = "/dashboard", isAdmin = false) {
    return render(appOn(address, isAdmin), { wrapper: QueryProvider });
}

/** The test browser has no window size, so it shows the menu of the computer and of the phone. */
function linksInTheMenus(name: string) {
    return screen
        .getAllByRole("navigation", { name: "Main" })
        .map((menu) => within(menu).getByRole("link", { name }));
}

test("the page is in the main part, and one link jumps to it", () => {
    openApp();

    const main = screen.getByRole("main");
    expect(within(main).getByRole("heading")).toHaveTextContent("My page");
    expect(main).toHaveAttribute("tabindex", "-1");

    const [firstLink] = screen.getAllByRole("link");
    expect(firstLink).toHaveAccessibleName("Skip to the page");
    expect(firstLink).toHaveAttribute("href", `#${main.id}`);
});

test.each(["/dashboard", "/dashboard/week"])(
    "both menus mark the dashboard on %s",
    (address) => {
        openApp(address);

        const links = linksInTheMenus("Dashboard");
        expect(links).toHaveLength(2);

        links.forEach((link) =>
            expect(link).toHaveAttribute("aria-current", "page"),
        );
    },
);

test("the menus mark nothing on a page that they do not have", () => {
    openApp("/dashboard-old");

    linksInTheMenus("Dashboard").forEach((link) =>
        expect(link).not.toHaveAttribute("aria-current"),
    );
});

test("every page in the menu needs a login", () => {
    [...menuPages, trashPage, ...userPages].forEach(({ address }) =>
        expect(PRIVATE_PAGES).toContain(address),
    );
});

test("the trash is the last page of the side menu", () => {
    openApp("/trash");

    const [sideMenu] = screen.getAllByRole("navigation", { name: "Main" });
    const links = within(sideMenu).getAllByRole("link");

    expect(links.at(-1)).toHaveAccessibleName("Trash");
    expect(links.at(-1)).toHaveAttribute("aria-current", "page");
});

test("the user menu shows who is logged in and changes the theme", async () => {
    const user = userEvent.setup();
    openApp();

    const button = screen.getByRole("button", { name: /^Your account:/ });
    expect(button).toHaveAccessibleName(
        "Your account: asha Rao asha@example.com",
    );
    expect(within(button).getByText("A")).toBeInTheDocument();

    await user.click(button);

    const darkTheme = await screen.findByRole("menuitemcheckbox", {
        name: "Dark theme",
    });
    expect(darkTheme).not.toBeChecked();

    await user.click(darkTheme);

    expect(darkTheme).toBeChecked();
    expect(document.documentElement).toHaveClass("dark");
});

test.each([
    ["Profile", "/profile"],
    ["Settings", "/settings"],
])(
    "the user menu opens %s, and marks it when it is open",
    async (name, address) => {
        const user = userEvent.setup();
        const app = openApp();

        await user.click(
            screen.getByRole("button", { name: /^Your account:/ }),
        );
        const link = await screen.findByRole("menuitem", { name });
        expect(link).toHaveAttribute("href", address);
        expect(link).not.toHaveAttribute("aria-current");

        app.rerender(appOn(address));

        expect(link).toHaveAttribute("aria-current", "page");
    },
);

test.each([true, false])(
    "only the admin sees the link to the admin area (admin: %s)",
    async (isAdmin) => {
        const user = userEvent.setup();
        openApp("/dashboard", isAdmin);

        await user.click(
            screen.getByRole("button", { name: /^Your account:/ }),
        );
        await screen.findByRole("menuitem", { name: "Settings" });

        const link = screen.queryByRole("menuitem", { name: "Admin" });

        if (isAdmin) {
            expect(link).toHaveAttribute("href", "/admin");
        } else {
            expect(link).not.toBeInTheDocument();
        }
    },
);

test("the user menu closes when the user opens the profile", async () => {
    const user = userEvent.setup();
    openApp();

    await user.click(screen.getByRole("button", { name: /^Your account:/ }));
    await user.click(await screen.findByRole("menuitem", { name: "Profile" }));

    await waitFor(() =>
        expect(screen.queryByRole("menu")).not.toBeInTheDocument(),
    );
});

test("the user menu logs out, and stays open until the login page is there", async () => {
    const user = userEvent.setup();
    const requests = fakeBackend({ status: 204 });
    openApp();

    await user.click(screen.getByRole("button", { name: /^Your account:/ }));
    const logOut = await screen.findByRole("menuitem", { name: "Log out" });
    await user.click(logOut);

    await waitFor(() => expect(openFreshPage).toHaveBeenCalledWith("/login"));
    expect(requests).toEqual([{ path: "/auth/logout", body: null }]);
    expect(logOut).toHaveAttribute("aria-busy", "true");
});

async function openPhoneMenu() {
    const user = userEvent.setup();
    const app = openApp();
    await user.click(screen.getByRole("button", { name: "Menu" }));

    return { user, app, menu: await screen.findByRole("dialog") };
}

test("the phone menu has all pages, the user and the theme", async () => {
    const { user, menu } = await openPhoneMenu();

    [...menuPages, trashPage, ...userPages].forEach(({ name, address }) =>
        expect(within(menu).getByRole("link", { name })).toHaveAttribute(
            "href",
            address,
        ),
    );
    expect(
        within(menu).getByRole("link", { name: "Dashboard" }),
    ).toHaveAttribute("aria-current", "page");
    expect(within(menu).getByText("asha@example.com")).toBeInTheDocument();

    const darkTheme = within(menu).getByRole("switch", { name: "Dark theme" });
    await user.click(darkTheme);

    expect(darkTheme).toBeChecked();
    expect(document.documentElement).toHaveClass("dark");
});

test("the phone menu logs out", async () => {
    const { user, menu } = await openPhoneMenu();
    fakeBackend({ status: 204 });

    await user.click(within(menu).getByRole("button", { name: "Log out" }));

    await waitFor(() => expect(openFreshPage).toHaveBeenCalledWith("/login"));
});

test("the phone menu closes when the user opens the profile", async () => {
    const { user, menu } = await openPhoneMenu();

    await user.click(within(menu).getByRole("link", { name: "Profile" }));

    await waitFor(() =>
        expect(screen.queryByRole("dialog")).not.toBeInTheDocument(),
    );
});

test("the phone menu closes when another page opens", async () => {
    const { app } = await openPhoneMenu();

    const isClosed = () =>
        waitFor(() =>
            expect(screen.queryByRole("dialog")).not.toBeInTheDocument(),
        );

    // For example with the back button of the browser, and then forward again.
    app.rerender(appOn("/notes"));
    await isClosed();

    app.rerender(appOn("/dashboard"));
    await isClosed();
});
