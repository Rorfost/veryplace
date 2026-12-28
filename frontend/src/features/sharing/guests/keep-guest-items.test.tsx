import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { Toaster } from "@/components/ui/toast";
import { fakeBackend } from "@/test/fake-backend";
import { someGuestItem } from "@/test/some-guest-item";
import { rememberGuestItem } from "./guest-items";
import { KeepGuestItems } from "./keep-guest-items";

function openPage(count: number) {
    for (let number = 1; number <= count; number++) {
        rememberGuestItem({
            ...someGuestItem,
            id: `${number}`,
            key: `key-${number}`,
        });
    }

    render(
        <>
            <KeepGuestItems />
            <Toaster />
        </>,
        { wrapper: QueryProvider },
    );

    return userEvent.setup();
}

const heading = () =>
    screen.queryByRole("heading", { name: "Keep what you shared before?" });
const keepButton = () => screen.getByRole("button", { name: "Keep them" });

test("asks nothing when this browser shared nothing", () => {
    openPage(0);

    expect(heading()).toBeNull();
});

test("moves everything into the account, and shows only a few of them", async () => {
    const requests = fakeBackend({
        status: 200,
        body: { keptIds: ["7", "6", "5", "4", "3", "2"] },
    });
    const user = openPage(7);

    expect(screen.getAllByRole("listitem")).toHaveLength(5);
    expect(screen.getByText("And 2 more")).toBeVisible();

    await user.click(keepButton());

    expect(
        (await screen.findAllByText("6 things moved into your account"))[0],
    ).toBeVisible();
    expect(heading()).toBeNull();
    expect(requests[0].path).toBe("/accounts/me/guest-items");
    expect(requests[0].body).toEqual({
        items: [7, 6, 5, 4, 3, 2, 1].map((number) => ({
            id: `${number}`,
            key: `key-${number}`,
        })),
    });
});

test("says so when nothing is left", async () => {
    fakeBackend({ status: 200, body: { keptIds: [] } });
    const user = openPage(1);

    await user.click(keepButton());

    expect(
        (await screen.findAllByText("They do not exist any more"))[0],
    ).toBeVisible();
    expect(heading()).toBeNull();
});

test("the list stays when it did not work", async () => {
    fakeBackend("no connection");
    const user = openPage(1);

    await user.click(keepButton());

    expect(
        await screen.findByText(/We could not reach VeryPlace/),
    ).toBeVisible();
    expect(heading()).toBeVisible();
});

test("somebody else on this computer can forget them", async () => {
    const user = openPage(1);

    await user.click(screen.getByRole("button", { name: "Forget them here" }));
    await user.click(screen.getByRole("button", { name: "Forget them" }));

    await waitFor(() => expect(heading()).toBeNull());
});
