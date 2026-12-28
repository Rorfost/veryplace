import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { fakeBackend } from "@/test/fake-backend";
import { someGuestItem } from "@/test/some-guest-item";
import { GuestItemList } from "./guest-item-list";
import { rememberGuestItem } from "./guest-items";

const text = {
    ...someGuestItem,
    id: "2",
    kind: "text" as const,
    shortUrl: "https://veryplace.example/s/our-wifi",
    label: "Wifi",
};

function openList() {
    rememberGuestItem(someGuestItem);
    rememberGuestItem(text);
    render(<GuestItemList />, { wrapper: QueryProvider });

    return userEvent.setup();
}

const paths = () =>
    screen.queryAllByRole("link").map((link) => link.textContent);

async function deleteWifi(user: ReturnType<typeof userEvent.setup>) {
    await user.click(
        screen.getByRole("button", { name: "Delete /s/our-wifi" }),
    );
    await user.click(
        within(screen.getByRole("alertdialog")).getByRole("button", {
            name: "Delete text",
        }),
    );
}

test("shows nothing when this browser shared nothing", () => {
    render(<GuestItemList />, { wrapper: QueryProvider });

    expect(screen.queryByRole("heading")).toBeNull();
});

test.each([204, 404])(
    "deletes one thing with its key (answer %i)",
    async (status) => {
        const requests = fakeBackend(
            status === 204
                ? { status }
                : {
                      status,
                      body: { code: "SHARED_ITEM_NOT_FOUND", detail: "Gone." },
                  },
        );
        const user = openList();
        expect(paths()).toEqual(["/s/our-wifi", "/s/k7m2xq9r"]);

        await deleteWifi(user);

        await waitFor(() => expect(paths()).toEqual(["/s/k7m2xq9r"]));
        expect(requests[0].path).toBe("/guest-items/2");

        const { headers } = vi.mocked(fetch).mock.calls[0][1] ?? {};
        expect(new Headers(headers).get("X-Item-Key")).toBe("a-secret-key");
    },
);

test("says why something cannot be deleted, and keeps it", async () => {
    fakeBackend({
        status: 403,
        body: { code: "SHARED_ITEM_LOCKED", detail: "We blocked this." },
    });
    const user = openList();

    await deleteWifi(user);

    expect(await screen.findByText("We blocked this.")).toBeVisible();
    await user.click(screen.getByRole("button", { name: "Cancel" }));
    expect(paths()).toHaveLength(2);
});

test("forgets the list only after a question, and without the backend", async () => {
    const requests = fakeBackend();
    const user = openList();

    await user.click(screen.getByRole("button", { name: "Forget them here" }));
    await user.click(screen.getByRole("button", { name: "Forget them" }));

    await waitFor(() => expect(paths()).toEqual([]));
    expect(requests).toEqual([]);
});
