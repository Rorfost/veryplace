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
            newItems: know(400),
            opens: know(0),
            trafficBytes: know(2 * MB),
            storageBytes: know((index - count + 10) * MB),
            databaseBytes: know(30 * MB),
        };
    });

    return { status: 200, body: { days } };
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
