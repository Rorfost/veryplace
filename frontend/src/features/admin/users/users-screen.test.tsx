import { render, screen, within } from "@testing-library/react";
import userEvent, { type UserEvent } from "@testing-library/user-event";
import { expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { fakeBackend } from "@/test/fake-backend";
import { someUser } from "@/test/some-user";
import type { UserRow } from "./queries";
import { UsersScreen } from "./users-screen";

vi.mock("next/navigation", () => ({ usePathname: () => "/admin/users" }));

const someRow: UserRow = {
    user: { ...someUser, signedUpAt: new Date().toISOString() },
    profile: { isPublic: false, photoUrl: null, blockReason: null },
    sharedItems: 12,
    opens: 3400,
    files: 1,
    usedBytes: 5 * 1024 * 1024,
};

const page = (items: UserRow[], nextCursor: string | null = null) => ({
    status: 200,
    body: { items, nextCursor },
});

function openUsers() {
    render(<UsersScreen />, { wrapper: QueryProvider });

    return userEvent.setup();
}

async function choose(user: UserEvent, order: string) {
    await user.click(screen.getByRole("button", { name: /^Order:/ }));
    await user.click(
        await screen.findByRole("menuitemcheckbox", { name: order }),
    );
}

test("shows the newest users, and each one has a page", async () => {
    const requests = fakeBackend(
        page([
            someRow,
            {
                ...someRow,
                user: {
                    ...someUser,
                    id: "user-2",
                    username: null,
                    name: "Ravi",
                    status: "BLOCKED",
                },
            },
        ]),
    );
    openUsers();

    const asha = await screen.findByRole("link", { name: "asha" });
    expect(asha).toHaveAttribute("href", "/admin/users/user-1");

    const [first, second] = within(screen.getByRole("list")).getAllByRole(
        "listitem",
    );
    expect(first).toHaveTextContent("Asha Rao, asha@example.com");
    expect(first).toHaveTextContent("Joined just now");
    expect(first).toHaveTextContent("12 shared things");
    // Without a username, the name is the title. So it does not stand there twice.
    expect(second).toHaveTextContent(/^RaviBlocked, asha@example\.com/);

    expect(requests[0].path).toBe("/admin/users");
});

test("the search and the filter work together", async () => {
    const requests = fakeBackend(page([someRow]), page([someRow]), page([]));
    const user = openUsers();
    await screen.findByRole("link", { name: "asha" });

    await user.click(screen.getByRole("radio", { name: "Blocked" }));
    await user.type(
        screen.getByRole("searchbox", { name: /^Search by username/ }),
        " a&b ",
    );

    expect(await screen.findByText("No user fits your search.")).toBeVisible();
    expect(requests.at(-1)?.path).toBe(
        "/admin/users?status=BLOCKED&search=a%26b",
    );
});

test("shows who needs the most space, and whose things are open the most", async () => {
    const top = { status: 200, body: [someRow] };
    const requests = fakeBackend(page([]), top, top);
    const user = openUsers();

    await choose(user, "Most space");
    const row = await screen.findByRole("listitem");
    expect(row).toHaveTextContent("5 MB");
    expect(row).toHaveTextContent("1 file");
    // It would do nothing here.
    expect(screen.queryByRole("searchbox")).not.toBeInTheDocument();

    await choose(user, "Most opens");
    expect(await screen.findByText("3,400 opens")).toBeVisible();

    expect(requests.slice(1).map(({ path }) => path)).toEqual([
        "/admin/top-users?by=SPACE",
        "/admin/top-users?by=OPENS",
    ]);
});

test("after a problem with the lists of the top users, the admin can try again", async () => {
    const detail = "Something went wrong.";
    fakeBackend(
        page([]),
        { status: 400, body: { code: "BAD_REQUEST", detail } },
        { status: 200, body: [] },
    );
    const user = openUsers();

    await choose(user, "Most space");
    expect(
        await screen.findByText("We could not load the users"),
    ).toBeVisible();
    await user.click(screen.getByRole("button", { name: "Try again" }));

    expect(
        await screen.findByText("Nobody is on this list yet."),
    ).toBeVisible();
});
