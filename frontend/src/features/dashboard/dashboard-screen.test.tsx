import { act, render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { Toaster } from "@/components/ui/toast";
import { LoginWatcher } from "@/features/account/session/login-watcher";
import type { CollectionPreview } from "@/features/collections/queries";
import { UploadsProvider } from "@/features/files/upload/uploads-provider";
import { asha } from "@/test/asha";
import { DashboardScreen } from "./dashboard-screen";
import type { Dashboard } from "./queries";

const push = vi.fn();

vi.mock("next/navigation", async () => ({
    ...(await import("@/test/next-address")),
    useRouter: () => ({ push }),
}));
vi.mock("next/link", () => import("@/test/next-link"));

/** It is already Thursday in India, and still Wednesday in Europe. */
const NOW = "2027-01-06T20:00:00Z";

const empty: Dashboard = { tasks: [], notes: [], bookmarks: [], links: [] };

const bookmark = {
    id: "b1",
    url: "https://www.example.com/goa",
    title: "Hotels in Goa",
    lookingUp: false,
    createdAt: NOW,
};

const link = {
    id: "l1",
    shortUrl: "https://veryplace.example/s/asha/trip",
    targetUrl: "https://example.com/trip",
    expiresAt: null,
    maxOpens: 10,
    openCount: 3,
    createdAt: NOW,
};

const taskOf = (id: string, title: string, date: string, time?: string) => ({
    id,
    title,
    due: { date, time: time ?? null },
});

let dashboard: Dashboard;
let collections: CollectionPreview[];
let isBroken: boolean;
let requests: { method: string; path: string; body?: unknown }[];

beforeEach(() => {
    vi.useFakeTimers({ toFake: ["Date"], now: new Date(NOW) });
    document.cookie = "XSRF-TOKEN=token; path=/";
    dashboard = empty;
    collections = [
        {
            id: "c1",
            name: "Goa",
            description: null,
            changedAt: NOW,
            isShared: false,
            things: [{ kind: "NOTE", count: 2 }],
        },
    ];
    isBroken = false;
    requests = [];

    vi.stubGlobal(
        "fetch",
        vi.fn(async (address: string, options: RequestInit) => {
            const path = address.replace(/^.*\/api\/v1/, "");
            const method = options.method ?? "GET";
            const body = options.body
                ? JSON.parse(String(options.body))
                : undefined;
            requests.push({ method, path, body });

            if (path === "/accounts/me") {
                return Response.json(asha);
            }

            if (path === "/accounts/me/settings") {
                return Response.json({
                    theme: "light",
                    timeZone: "Asia/Kolkata",
                });
            }

            if (isBroken) {
                return Response.json(
                    { code: "NOT_NOW", detail: "Something went wrong." },
                    { status: 400 },
                );
            }

            if (path === "/bookmarks") {
                return Response.json({ bookmark, isNew: true });
            }

            if (path === "/collections") {
                if (method === "POST") {
                    return Response.json({ id: "c2", ...body });
                }

                return Response.json({ items: collections });
            }

            return Response.json(path === "/dashboard" ? dashboard : {});
        }),
    );
});

function open() {
    render(
        <LoginWatcher account={asha}>
            <UploadsProvider>
                <DashboardScreen />
                <Toaster />
            </UploadsProvider>
        </LoginWatcher>,
        { wrapper: QueryProvider },
    );
}

/** One of the five lists, after it is there. */
const part = async (name: string) =>
    within(await screen.findByRole("region", { name }));

const changesOfTasks = () =>
    requests
        .filter(({ method }) => method === "PATCH")
        .map(({ path, body }) => [path, body]);

test("greets the user with the first name", () => {
    open();

    expect(screen.getByRole("heading", { name: "Hello, Asha" })).toBeVisible();
});

test("shows the collections of the user", async () => {
    open();
    const list = await part("Recent collections");

    expect(await list.findByRole("link", { name: "Goa" })).toHaveAttribute(
        "href",
        "/collections/c1",
    );
    expect(list.getByText("2 notes")).toBeVisible();
    expect(screen.queryByText(/^What do you want to put/)).toBeNull();
});

test("somebody new starts with a collection", async () => {
    collections = [];
    const user = userEvent.setup();
    open();
    const start = await part("What do you want to put together?");

    await user.type(start.getByRole("textbox", { name: "Name" }), "My move");
    await user.click(start.getByRole("button", { name: "Create collection" }));

    await waitFor(() => expect(push).toHaveBeenCalledWith("/collections/c2"));
    expect(requests).toContainEqual({
        method: "POST",
        path: "/collections",
        body: { name: "My move" },
    });
});

test("the first step does not come back after a skip", async () => {
    collections = [];
    const user = userEvent.setup();
    open();
    const start = await part("What do you want to put together?");

    await user.click(start.getByRole("button", { name: "Skip" }));

    expect(screen.queryByText(/^What do you want to put/)).toBeNull();
    expect(localStorage.length).toBe(1);
    localStorage.clear();
});

test("shows what is due, with the day where the user is", async () => {
    dashboard = {
        ...empty,
        tasks: [
            taskOf("t1", "Pay the rent", "2027-01-06"),
            taskOf("t2", "Call the bank", "2027-01-07", "18:30"),
        ],
    };
    open();
    const tasks = await part("Due soon");

    expect(tasks.getByRole("link", { name: /Pay the rent/ })).toHaveAttribute(
        "href",
        "/tasks/t1",
    );
    // The time zone of the user comes with the settings. Until then, the device decides.
    expect(await tasks.findByText("Yesterday")).toHaveClass("text-error");

    expect(tasks.getByText("Today at 18:30")).not.toHaveClass("text-error");
    expect(tasks.getByRole("link", { name: "All tasks" })).toHaveAttribute(
        "href",
        "/tasks",
    );
});

test("shows the newest notes, bookmarks and links", async () => {
    dashboard = {
        ...empty,
        notes: [
            {
                id: "n1",
                title: null,
                preview: "Hotel and train\nPack the bag",
                changedAt: NOW,
            },
        ],
        bookmarks: [bookmark],
        links: [link],
    };
    open();
    const notes = await part("Recent notes");
    const bookmarks = await part("Recent bookmarks");
    const links = await part("Recent links");

    expect(
        notes.getByRole("link", { name: "Hotel and train" }),
    ).toHaveAttribute("href", "/notes/n1");
    expect(notes.getByText("Pack the bag")).toBeVisible();

    const website = bookmarks.getByRole("link", { name: /Hotels in Goa/ });
    expect(website).toHaveAttribute("href", bookmark.url);
    expect(website).toHaveAttribute("target", "_blank");
    expect(website).toHaveAttribute("rel", "noreferrer");
    expect(bookmarks.getByText("example.com")).toBeVisible();

    expect(links.getByRole("link", { name: "/s/asha/trip" })).toHaveAttribute(
        "href",
        "/links/l1",
    );
    expect(links.getByText("3 of 10 opens")).toBeVisible();
    expect(links.getByRole("button", { name: /^Copy link/ })).toBeVisible();
});

test("says what will stand in each empty list", async () => {
    open();

    expect(
        await screen.findByText("Nothing is due in the next 7 days."),
    ).toBeVisible();
    expect(screen.getAllByText(/will stand here/)).toHaveLength(3);
});

test("a done task stays in its place, and the user can open it again", async () => {
    dashboard = {
        ...empty,
        tasks: [taskOf("t1", "Pay the rent", "2027-01-06")],
    };
    const user = userEvent.setup();
    open();
    const box = await screen.findByRole("checkbox", {
        name: "Done: Pay the rent",
    });

    await user.click(box);
    expect(box).toBeChecked();
    expect(screen.getByText("Pay the rent")).toHaveClass("line-through");

    await user.click(box);
    expect(box).not.toBeChecked();

    await waitFor(() =>
        expect(changesOfTasks()).toEqual([
            ["/tasks/t1", { done: true }],
            ["/tasks/t1", { done: false }],
        ]),
    );
});

test("a task is open again when we could not save the change", async () => {
    dashboard = {
        ...empty,
        tasks: [taskOf("t1", "Pay the rent", "2027-01-06")],
    };
    const user = userEvent.setup();
    open();
    const box = await screen.findByRole("checkbox");

    isBroken = true;
    await user.click(box);

    expect(await screen.findByText("Something went wrong.")).toBeVisible();
    expect(box).not.toBeChecked();
});

test("a newer dashboard knows better if a task is done", async () => {
    dashboard = {
        ...empty,
        tasks: [taskOf("t1", "Pay the rent", "2027-01-06")],
    };
    const user = userEvent.setup();
    open();
    const box = await screen.findByRole("checkbox");
    await user.click(box);
    await waitFor(() => expect(changesOfTasks()).toHaveLength(1));

    // The user opened the task again on another device, and comes back to this window.
    vi.setSystemTime(new Date("2027-01-06T20:05:00Z"));
    act(() => void window.dispatchEvent(new Event("visibilitychange")));

    await waitFor(() => expect(box).not.toBeChecked());
});

test("can try again when the page does not load", async () => {
    isBroken = true;
    const user = userEvent.setup();
    open();

    expect(
        await screen.findByText("We could not load your things"),
    ).toBeVisible();

    isBroken = false;
    await user.click(screen.getByRole("button", { name: "Try again" }));

    expect(await part("Due soon")).toBeDefined();
});

test("saves a website from the box, and shows it in the list", async () => {
    const user = userEvent.setup();
    open();
    await part("Recent bookmarks");

    dashboard = { ...empty, bookmarks: [bookmark] };
    await user.type(
        screen.getByRole("textbox", { name: "Paste, type or drop anything" }),
        "example.com/goa{Enter}",
    );

    expect(
        await screen.findByRole("link", { name: /Hotels in Goa/ }),
    ).toBeVisible();
    expect(requests.find(({ path }) => path === "/bookmarks")?.body).toEqual({
        url: "example.com/goa",
    });
});

test("puts everything into the chosen collection", async () => {
    const user = userEvent.setup();
    open();

    await user.click(
        await screen.findByRole("combobox", { name: "Collection: none" }),
    );
    await user.click(await screen.findByRole("option", { name: "Goa" }));
    await user.type(
        screen.getByRole("textbox", { name: "Paste, type or drop anything" }),
        "Pack the bag{Enter}",
    );

    expect(await screen.findByText("Note saved:")).toBeVisible();
    const note = requests.find(({ path }) => path === "/notes")!;
    expect(
        requests.find(({ path }) => path === "/collections/c1/things")?.body,
    ).toEqual({
        things: [{ kind: "NOTE", id: (note.body as { id: string }).id }],
    });
});
