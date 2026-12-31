import { fireEvent, render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { fakeBackend } from "@/test/fake-backend";
import { NumbersScreen } from "./numbers-screen";
import type { DayNumbers } from "./queries";

vi.mock("next/navigation", () => ({ usePathname: () => "/admin/numbers" }));

const MB = 1024 * 1024;

/** The last day is 30 January 2026. Only the last three days have numbers. */
function answer(count: number) {
    const days = Array.from({ length: count }, (_, index): DayNumbers => {
        const isKnown = index >= count - 3;
        const know = (value: number) => (isKnown ? value : null);

        return {
            day: new Date(Date.UTC(2026, 0, 31 - count + index))
                .toISOString()
                .slice(0, 10),
            newUsers: know(1),
            startedUsers: know(1),
            returnedUsers: null,
            newItems: know(400),
            opens: know(0),
            trafficBytes: know(2 * MB),
            storageBytes: know((index - count + 10) * MB),
            databaseBytes: know(30 * MB),
            visits: know(50),
            activeUsers: know(10),
            newCollections: know(1),
            newNotes: know(1),
            newFiles: know(1),
            newTasks: know(1),
            newBookmarks: know(1),
        };
    });

    return {
        status: 200,
        body: {
            days,
            visits: {
                areas: [
                    { name: "HOME", visits: 90 },
                    { name: "SHARED", visits: 60 },
                ],
                devices: [{ name: "PHONE", visits: 150 }],
                sources: [{ name: "DIRECT", visits: 150 }],
            },
            reports: { decisions: 2, typicalMinutes: 95 },
        },
    };
}

function openNumbers() {
    render(<NumbersScreen />, { wrapper: QueryProvider });

    return userEvent.setup();
}

const chart = async (title: string) =>
    within(await screen.findByRole("region", { name: title }));

test("adds up what happened, since the first day that we know", async () => {
    const requests = fakeBackend(answer(30));
    openNumbers();

    const users = await chart("New users");
    expect(users.getByText("3 users")).toBeVisible();
    expect(users.getByText("since 28 Jan")).toBeVisible();

    expect(
        (await chart("New shared things")).getByText("1,200 things"),
    ).toBeVisible();
    expect((await chart("Opens")).getByText("0 opens")).toBeVisible();
    expect((await chart("Traffic")).getByText("6 MB")).toBeVisible();

    expect(requests[0].path).toBe("/admin/daily-numbers?days=30");
    expect(screen.getByRole("link", { name: "Over time" })).toHaveAttribute(
        "aria-current",
        "page",
    );
});

test("shows how many new users stay, and how fast we decide", async () => {
    const { days, visits } = answer(30).body;
    const reports = { decisions: 1, typicalMinutes: 60 * 24 * 3 };

    // The newest day does not count, because its users still have time.
    days[28] = { ...days[28], newUsers: 7, startedUsers: 1, returnedUsers: 4 };
    days[29] = { ...days[29], newUsers: 100, startedUsers: null };
    fakeBackend({ status: 200, body: { days, visits, reports } });
    openNumbers();

    const figures = within(
        await screen.findByRole("region", {
            name: "Does VeryPlace work for people?",
        }),
    );
    const figure = (name: string) => figures.getByText(name).nextElementSibling;

    expect(
        figure("New users who saved or shared something on their first day"),
    ).toHaveTextContent("25%2 of 8");
    expect(
        figure("New users who came back in the next 7 days"),
    ).toHaveTextContent("57%4 of 7");
    expect(
        figure("Typical time until we decide about a report"),
    ).toHaveTextContent("3 days1 decision");
});

test("the space is the one of today, and never a sum", async () => {
    fakeBackend(answer(30));
    openNumbers();

    const files = await chart("Files and photos");
    expect(files.getByText("today").previousElementSibling).toHaveTextContent(
        /^9 MB$/,
    );
});

test("a day without a number says so, and is not a zero", async () => {
    fakeBackend(answer(30));
    openNumbers();

    const opens = await chart("Opens");
    const slider = opens.getByRole("slider", { name: "Opens each day" });

    fireEvent.change(slider, { target: { value: "0" } });
    expect(slider).toHaveAttribute(
        "aria-valuetext",
        "Thursday 1 January: Not known",
    );

    fireEvent.change(slider, { target: { value: "28" } });
    expect(slider).toHaveAttribute(
        "aria-valuetext",
        "Thursday 29 January: 0 opens",
    );
});

test("a year has one bar for each week", async () => {
    const requests = fakeBackend(answer(30), answer(364));
    const user = openNumbers();

    await chart("New users");
    await user.click(screen.getByRole("radio", { name: "1 year" }));

    expect(
        await screen.findByRole("slider", { name: "New users each week" }),
    ).toHaveAttribute("max", "51");
    expect(requests[1].path).toBe("/admin/daily-numbers?days=364");

    const files = await chart("Files and photos");
    const slider = files.getByRole("slider");
    expect(slider).toHaveAttribute(
        "aria-valuetext",
        expect.stringMatching(/: 9 MB$/),
    );
});

test("after a problem, the admin can try again", async () => {
    const problem = {
        status: 400,
        body: { code: "BAD_REQUEST", detail: "Something went wrong." },
    };
    fakeBackend(problem, answer(30));
    const user = openNumbers();

    expect(await screen.findByText("Something went wrong.")).toBeVisible();
    await user.click(screen.getByRole("button", { name: "Try again" }));

    await chart("New users");
});
