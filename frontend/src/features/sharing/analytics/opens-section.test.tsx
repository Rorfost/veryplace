import { fireEvent, render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { fakeBackend } from "@/test/fake-backend";
import { someLink } from "@/test/some-link";
import type { SharedItem } from "../owner/item-state";
import { OpensSection } from "./opens-section";
import type { Analytics } from "./queries";

/** The last day is 30 January 2026. */
function answer(opensOfDays: number[], changes: Partial<Analytics> = {}) {
    const firstDay = 31 - opensOfDays.length;

    return {
        status: 200,
        body: {
            opens: opensOfDays.reduce((sum, opens) => sum + opens, 0),
            days: opensOfDays.map((opens, index) => ({
                date: new Date(Date.UTC(2026, 0, firstDay + index))
                    .toISOString()
                    .slice(0, 10),
                opens,
            })),
            websites: [],
            devices: [],
            ...changes,
        } satisfies Analytics,
    };
}

function showOpens(changes: Partial<SharedItem> = {}) {
    render(
        <OpensSection
            kind="link"
            item={{ ...someLink, openCount: 20, ...changes }}
            itemKey={["links", "one", "1"]}
            path="/links/{linkId}/analytics"
        />,
        { wrapper: QueryProvider },
    );

    return userEvent.setup();
}

const thirtyDays = [...Array<number>(27).fill(0), 4, 1, 7];

test("shows all opens, and those of one day with the arrow keys", async () => {
    const requests = fakeBackend(answer(thirtyDays));
    const user = showOpens();

    expect(await screen.findByText("12 opens")).toBeVisible();
    expect(screen.getByText("in the last 30 days")).toBeVisible();
    expect(screen.getByText("20 opens since the start")).toBeVisible();

    const query = new URLSearchParams(requests[0].path.split("?")[1]);
    expect(query.get("days")).toBe("30");
    expect(query.get("timeZone")).toBe(
        Intl.DateTimeFormat().resolvedOptions().timeZone,
    );

    const slider = screen.getByRole("slider", { name: "Opens each day" });
    await user.click(screen.getByRole("radio", { name: "30 days" }));
    await user.tab();
    expect(slider).toHaveFocus();
    expect(screen.getByText("7 opens")).toBeVisible();
    expect(slider).toHaveAttribute(
        "aria-valuetext",
        "Friday 30 January: 7 opens",
    );

    fireEvent.change(slider, { target: { value: "28" } });
    expect(screen.getByText("1 open")).toBeVisible();
    expect(
        screen.getByText("Thursday 29 January", { selector: "span" }),
    ).toBeVisible();

    await user.tab();
    expect(screen.getByText("12 opens")).toBeVisible();
});

test("the same numbers are in a table, with today first", async () => {
    fakeBackend(answer(thirtyDays));
    const user = showOpens();

    await user.click(await screen.findByText("Show as a table"));

    const [, today, yesterday] = screen.getAllByRole("row");
    expect(today).toHaveTextContent("Friday 30 January7");
    expect(yesterday).toHaveTextContent("Thursday 29 January1");
});

test("says where people came from and with which device", async () => {
    fakeBackend(
        answer([12], {
            websites: [
                { website: "instagram.com", opens: 6 },
                { website: null, opens: 4 },
            ],
            devices: [
                { device: "PHONE", opens: 9 },
                { device: "COMPUTER", opens: 3 },
            ],
        }),
    );
    showOpens();

    const websites = await screen.findByRole("region", {
        name: "Where they came from",
    });
    expect(
        within(websites)
            .getAllByRole("listitem")
            .map((row) => row.textContent),
    ).toEqual(["instagram.com6", "Unknown4", "Others2"]);

    const devices = screen.getByRole("region", { name: "Devices" });
    expect(
        within(devices)
            .getAllByRole("listitem")
            .map((row) => row.textContent),
    ).toEqual(["Phone9", "Computer3"]);
});

test("one year is shown in weeks", async () => {
    const requests = fakeBackend(
        answer(thirtyDays),
        answer(Array<number>(364).fill(1)),
    );
    const user = showOpens();
    await screen.findByText("12 opens");

    await user.click(screen.getByRole("radio", { name: "1 year" }));

    expect(await screen.findByText("in the last 52 weeks")).toBeVisible();
    expect(screen.getByText("364 opens")).toBeVisible();
    expect(
        screen.getByRole("slider", { name: "Opens each week" }),
    ).toHaveAttribute("max", "51");
    expect(requests[1].path).toContain("days=364");
});

test("without any open, it does not ask for numbers", () => {
    const requests = fakeBackend();
    showOpens({ openCount: 0 });

    expect(screen.getByText(/Nobody opened this link yet/)).toBeVisible();
    expect(screen.queryByRole("radiogroup")).toBeNull();
    expect(requests).toHaveLength(0);
});

test("says when nobody came in the chosen days", async () => {
    fakeBackend(answer(Array<number>(30).fill(0)));
    showOpens();

    expect(
        await screen.findByText("Nobody opened it in this time."),
    ).toBeVisible();
    expect(screen.getByRole("radiogroup")).toBeVisible();
});

test("shows how much of the limit is used", async () => {
    fakeBackend(answer(thirtyDays));
    showOpens({ maxOpens: 50 });

    expect(await screen.findByText("20 of 50 opens are used")).toBeVisible();
});

test("can try again when the numbers do not load", async () => {
    fakeBackend(
        { status: 400, body: { code: "BAD_REQUEST", detail: "No." } },
        answer(thirtyDays),
    );
    const user = showOpens();

    expect(
        await screen.findByText("We could not load the numbers"),
    ).toBeVisible();
    await user.click(screen.getByRole("button", { name: "Try again" }));

    expect(await screen.findByText("12 opens")).toBeVisible();
});

test("a file has downloads, and explains what counts", async () => {
    fakeBackend(answer(thirtyDays));
    render(
        <OpensSection
            kind="file"
            counted="download"
            item={{ ...someLink, openCount: 12, maxOpens: 20 }}
            itemKey={["files", "one", "1"]}
            path="/files/{fileId}/analytics"
        />,
        { wrapper: QueryProvider },
    );

    expect(screen.getByRole("heading", { name: "Downloads" })).toBeVisible();
    expect(await screen.findByText("12 downloads")).toBeVisible();
    expect(screen.getByText("12 of 20 downloads are used")).toBeVisible();
    expect(
        screen.getByRole("slider", { name: "Downloads each day" }),
    ).toHaveAttribute("aria-valuetext", "Friday 30 January: 7 downloads");
    expect(
        screen.getByText(/^Only a click on “Download file” counts/),
    ).toBeInTheDocument();
    // Nothing on the page still speaks about opens.
    expect(screen.queryByText(/\bopens\b/)).not.toBeInTheDocument();
});
