import { QueryClientProvider } from "@tanstack/react-query";
import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { renderToString } from "react-dom/server";
import { afterEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { Toaster } from "@/components/ui/toast";
import { createQueryClient, SETTINGS_KEY } from "@/lib/query-client";
import { fakeBackend } from "@/test/fake-backend";
import { AccountTimeZone } from "./account-time-zone";
import { TimeZoneSection } from "./time-zone-section";

const settings = (timeZone: string | null) => ({
    status: 200,
    body: { theme: null, timeZone },
});

/** The device of the user is there. Some browsers still say "Calcutta". */
function deviceIn(timeZone: string) {
    const { resolvedOptions } = Intl.DateTimeFormat.prototype;

    vi.spyOn(
        Intl.DateTimeFormat.prototype,
        "resolvedOptions",
    ).mockImplementation(function (this: Intl.DateTimeFormat) {
        return { ...resolvedOptions.call(this), timeZone };
    });
}

afterEach(() => vi.restoreAllMocks());

test("a new account gets the time zone of the device, only one time", async () => {
    deviceIn("Asia/Calcutta");
    const requests = fakeBackend(settings(null), settings("Asia/Kolkata"));

    render(<AccountTimeZone />, { wrapper: QueryProvider });

    await waitFor(() => expect(requests).toHaveLength(2));
    expect(requests[1]).toEqual({
        path: "/accounts/me/settings",
        body: { timeZone: "Asia/Kolkata" },
    });
});

test("does not ask again and again when it cannot be saved", async () => {
    const requests = fakeBackend(settings(null), { status: 500 });

    render(<AccountTimeZone />, { wrapper: QueryProvider });

    await waitFor(() => expect(requests).toHaveLength(2));
    await new Promise((resolve) => setTimeout(resolve, 100));
    expect(requests).toHaveLength(2);
});

test("keeps the time zone of the account on a journey", async () => {
    deviceIn("Europe/London");
    const requests = fakeBackend(
        settings("Asia/Kolkata"),
        settings("Europe/London"),
    );
    const user = userEvent.setup();

    render(
        <>
            <AccountTimeZone />
            <TimeZoneSection />
        </>,
        { wrapper: QueryProvider },
    );

    expect(
        await screen.findByRole("combobox", { name: "Time zone: Kolkata" }),
    ).toHaveTextContent("GMT+5:30");
    expect(requests).toHaveLength(1);

    await user.click(screen.getByRole("button", { name: "Use London" }));

    expect(
        await screen.findByRole("combobox", { name: "Time zone: London" }),
    ).toBeVisible();
    expect(requests[1].body).toEqual({ timeZone: "Europe/London" });
    await waitFor(() =>
        expect(screen.queryByRole("button", { name: "Use London" })).toBeNull(),
    );
});

test("finds a city by its name", async () => {
    const requests = fakeBackend(
        settings("Asia/Kolkata"),
        settings("America/New_York"),
    );
    const user = userEvent.setup();
    render(<TimeZoneSection />, { wrapper: QueryProvider });

    await user.click(
        await screen.findByRole("combobox", { name: "Time zone: Kolkata" }),
    );
    await user.type(
        await screen.findByRole("combobox", { name: "Find a city" }),
        "new york",
    );
    await user.click(await screen.findByRole("option", { name: /New York/ }));

    await waitFor(() =>
        expect(requests[1].body).toEqual({ timeZone: "America/New_York" }),
    );
});

test("goes back when a new time zone cannot be saved", async () => {
    deviceIn("Europe/London");
    fakeBackend(settings("Asia/Kolkata"), { status: 500 });
    const user = userEvent.setup();
    render(
        <>
            <TimeZoneSection />
            <Toaster />
        </>,
        { wrapper: QueryProvider },
    );

    await user.click(await screen.findByRole("button", { name: "Use London" }));

    expect(await screen.findByText("That did not work")).toBeVisible();
    expect(
        screen.getByRole("combobox", { name: "Time zone: Kolkata" }),
    ).toBeVisible();
});

test("the first look is the one of the server, also when the settings are here already", async () => {
    fakeBackend(settings("Asia/Kolkata"));
    const queryClient = createQueryClient();
    const page = (
        <QueryClientProvider client={queryClient}>
            <TimeZoneSection />
        </QueryClientProvider>
    );
    const container = document.createElement("div");
    document.body.append(container);
    container.innerHTML = renderToString(page);

    // Another part of the app asked for them, and the answer was faster than this page.
    queryClient.setQueryData(SETTINGS_KEY, settings("Asia/Kolkata").body);
    const drawAgain = vi.fn();
    render(page, { container, hydrate: true, onRecoverableError: drawAgain });

    expect(
        await screen.findByRole("combobox", { name: "Time zone: Kolkata" }),
    ).toBeVisible();
    expect(drawAgain).not.toHaveBeenCalled();
});
