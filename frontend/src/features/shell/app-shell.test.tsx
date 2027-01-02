import {
    fireEvent,
    render,
    screen,
    waitFor,
    within,
} from "@testing-library/react";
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
import { menuPages, searchPage, trashPage, userPages } from "./menu-pages";

const push = vi.fn();
vi.mock("next/navigation", () => ({
    usePathname: vi.fn(),
    useRouter: () => ({ push }),
}));
vi.mock("@/lib/fresh-page");

beforeEach(() => {
    vi.mocked(openFreshPage).mockReset();
    push.mockReset();
});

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
    "both menus mark the start page on %s",
    (address) => {
        openApp(address);

        const links = linksInTheMenus("Home");
        expect(links).toHaveLength(2);

        links.forEach((link) =>
            expect(link).toHaveAttribute("aria-current", "page"),
        );
    },
);

test("the menus mark nothing on a page that they do not have", () => {
    openApp("/dashboard-old");

    linksInTheMenus("Home").forEach((link) =>
        expect(link).not.toHaveAttribute("aria-current"),
    );
});

test("every page in the menu needs a login, except Discover", () => {
    const open = [searchPage, ...menuPages, trashPage, ...userPages]
        .map(({ address }) => address)
        .filter((address) => !PRIVATE_PAGES.includes(address));

    expect(open).toEqual(["/discover"]);
});

test("the trash is the last page of the side menu", () => {
    openApp("/trash");

    const [sideMenu] = screen.getAllByRole("navigation", { name: "Main" });
    const links = within(sideMenu).getAllByRole("link");

    expect(links.at(-1)).toHaveAccessibleName("Trash");
    expect(links.at(-1)).toHaveAttribute("aria-current", "page");
});

test("the search is one click away, on a computer and on a phone", () => {
    openApp("/search");

    const links = screen.getAllByRole("link", { name: "Search" });

    expect(links).toHaveLength(2);
    links.forEach((link) => {
        expect(link).toHaveAttribute("href", "/search");
        expect(link).toHaveAttribute("aria-current", "page");
    });
});

test.each([{ ctrlKey: true }, { metaKey: true }])(
    "a shortcut opens the search: %o",
    (keys) => {
        openApp();

        const isNormal = fireEvent.keyDown(document.body, {
            key: "k",
            ...keys,
        });

        expect(push).toHaveBeenCalledWith("/search");
        // Some browsers have their own search on these keys.
        expect(isNormal).toBe(false);
    },
);

test("the shortcut never takes a key from the page or from a dialog", () => {
    openApp();
    const heading = screen.getByRole("heading");

    fireEvent.keyDown(heading, { key: "k" });
    fireEvent.keyDown(heading, { key: "k", ctrlKey: true, shiftKey: true });

    // The editor of a note does this for a link.
    heading.addEventListener("keydown", (event) => event.preventDefault());
    fireEvent.keyDown(heading, { key: "k", ctrlKey: true });

    const dialog = document.createElement("div");
    dialog.role = "dialog";
    document.body.append(dialog);
    fireEvent.keyDown(dialog, { key: "k", ctrlKey: true });
    dialog.remove();

    expect(push).not.toHaveBeenCalled();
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
    ["Profile", "/u/asha"],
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

async function openOnPhone(button: "Menu" | "Open your account") {
    const user = userEvent.setup();
    const app = openApp();
    await user.click(screen.getByRole("button", { name: button }));

    return { user, app, sheet: await screen.findByRole("dialog") };
}

test("the phone menu has all pages, and nothing about the account", async () => {
    const { sheet } = await openOnPhone("Menu");

    const links = within(sheet).getAllByRole("link");
    expect(links.map((link) => link.getAttribute("href"))).toEqual(
        [...menuPages, trashPage].map(({ address }) => address),
    );
    expect(within(sheet).getByRole("link", { name: "Home" })).toHaveAttribute(
        "aria-current",
        "page",
    );
});

test("the account on a phone has the profile, the settings and the theme", async () => {
    const { user, sheet } = await openOnPhone("Open your account");

    expect(within(sheet).getByText("asha@example.com")).toBeInTheDocument();
    expect(
        within(sheet).getByRole("link", { name: "Settings" }),
    ).toHaveAttribute("href", "/settings");

    const darkTheme = within(sheet).getByRole("switch", { name: "Dark theme" });
    await user.click(darkTheme);

    expect(darkTheme).toBeChecked();
    expect(document.documentElement).toHaveClass("dark");

    const profile = within(sheet).getByRole("link", { name: "Profile" });
    expect(profile).toHaveAttribute("href", "/u/asha");
    await user.click(profile);

    await waitFor(() =>
        expect(screen.queryByRole("dialog")).not.toBeInTheDocument(),
    );
});

test("the account on a phone logs out", async () => {
    const { user, sheet } = await openOnPhone("Open your account");
    fakeBackend({ status: 204 });

    await user.click(within(sheet).getByRole("button", { name: "Log out" }));

    await waitFor(() => expect(openFreshPage).toHaveBeenCalledWith("/login"));
});

test("the phone menu closes when another page opens", async () => {
    const { app } = await openOnPhone("Menu");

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
