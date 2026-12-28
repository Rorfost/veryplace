import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { Toaster } from "@/components/ui/toast";
import { fakeBackend } from "@/test/fake-backend";
import { DeviceSection } from "./device-section";

const hoursAgo = (hours: number) =>
    new Date(Date.now() - hours * 60 * 60 * 1000).toISOString();

const laptop = {
    id: "1",
    browser: "Chrome",
    system: "Windows",
    lastUsedAt: hoursAgo(0),
    current: true,
};

const phone = {
    id: "2",
    browser: "Safari",
    system: "iPhone",
    lastUsedAt: hoursAgo(2),
    current: false,
};

/** From before we saved the browser. */
const unknown = {
    id: "3",
    browser: null,
    system: null,
    lastUsedAt: hoursAgo(72),
    current: false,
};

const ok = (...devices: unknown[]) => ({ status: 200, body: devices });
const done = { status: 204 };

function openDevices() {
    render(
        <>
            <DeviceSection />
            <Toaster />
        </>,
        { wrapper: QueryProvider },
    );

    return userEvent.setup();
}

const devices = () => screen.findAllByRole("listitem");
const heading = () => screen.getByRole("heading", { name: "Devices" });

test("shows every device, and which one this is", async () => {
    fakeBackend(ok(laptop, phone, unknown));

    openDevices();
    expect(screen.getByRole("status")).toHaveTextContent(
        "Loading your devices…",
    );

    const [first, second, third] = await devices();
    expect(first).toHaveTextContent("Chrome on Windows");
    expect(first).toHaveTextContent("This device");
    expect(within(first).queryByRole("button")).not.toBeInTheDocument();
    expect(second).toHaveTextContent("Safari on iPhone");
    expect(second).toHaveTextContent("Last used 2 hours ago");
    expect(third).toHaveTextContent("Unknown device");
    expect(third).toHaveTextContent("Last used 3 days ago");
});

test("logs out one device", async () => {
    const requests = fakeBackend(
        ok(laptop, phone, unknown),
        done,
        ok(laptop, unknown),
    );
    const user = openDevices();
    await devices();

    await user.click(
        screen.getByRole("button", { name: /^Log out Safari on iPhone/ }),
    );

    expect(
        await screen.findByText("Safari on iPhone is logged out"),
    ).toBeVisible();
    expect(await devices()).toHaveLength(2);
    expect(requests.map(({ path }) => path)).toEqual([
        "/sessions",
        "/sessions/2",
        "/sessions",
    ]);
    // The button is gone, so the focus must not get lost.
    expect(heading()).toHaveFocus();
});

test("a device that is already logged out only leaves the list", async () => {
    fakeBackend(
        ok(laptop, phone),
        {
            status: 404,
            body: {
                code: "SESSION_NOT_FOUND",
                detail: "This device is already logged out.",
            },
        },
        ok(laptop),
    );
    const user = openDevices();
    await devices();

    await user.click(screen.getByRole("button", { name: /^Log out Safari/ }));

    expect(
        await screen.findByText("Safari on iPhone is logged out"),
    ).toBeVisible();
    expect(await devices()).toHaveLength(1);
});

test("says when a device is still logged in", async () => {
    // The list is loaded again too. That needs seconds to fail, and the message must not wait.
    fakeBackend(
        ok(laptop, phone),
        "no connection",
        "no connection",
        "no connection",
        "no connection",
    );
    const user = openDevices();
    await devices();

    await user.click(screen.getByRole("button", { name: /^Log out Safari/ }));

    expect(
        await screen.findByText("Safari on iPhone is still logged in"),
    ).toBeVisible();
    expect(await devices()).toHaveLength(2);
});

test("logs out all other devices after a question", async () => {
    const requests = fakeBackend(ok(laptop, phone, unknown), done, ok(laptop));
    const user = openDevices();
    await devices();

    await user.click(
        screen.getByRole("button", { name: "Log out all other devices" }),
    );
    const dialog = await screen.findByRole("alertdialog", {
        name: "Log out all other devices?",
    });
    expect(requests).toHaveLength(1);

    await user.click(
        within(dialog).getByRole("button", { name: "Log out all" }),
    );

    expect(
        await screen.findByText("All other devices are logged out"),
    ).toBeVisible();
    expect(await devices()).toHaveLength(1);
    expect(requests[1].path).toBe("/sessions/others");
    expect(
        screen.queryByRole("button", { name: "Log out all other devices" }),
    ).not.toBeInTheDocument();
});

test("one other device needs no button for all", async () => {
    fakeBackend(ok(laptop, phone));

    openDevices();

    expect(await devices()).toHaveLength(2);
    expect(
        screen.queryByRole("button", { name: "Log out all other devices" }),
    ).not.toBeInTheDocument();
});

test("the user can try again when the list did not load", async () => {
    // An error that would be the same again, so the page does not try it alone.
    fakeBackend(
        { status: 429, body: { code: "TOO_MANY_REQUESTS", detail: "Wait." } },
        ok(laptop),
    );
    const user = openDevices();

    expect(await screen.findByRole("alert")).toHaveTextContent(
        "We could not load your devices",
    );
    await user.click(screen.getByRole("button", { name: "Try again" }));

    expect(await devices()).toHaveLength(1);
    await waitFor(() =>
        expect(screen.queryByRole("alert")).not.toBeInTheDocument(),
    );
});
