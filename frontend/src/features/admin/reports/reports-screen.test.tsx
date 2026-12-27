import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { fakeBackend } from "@/test/fake-backend";
import type { ReportCase } from "./queries";
import { ReportsScreen } from "./reports-screen";

vi.mock("next/navigation", () => ({ usePathname: () => "/admin/reports" }));

const someCase: ReportCase = {
    id: "case-1",
    status: "NEW",
    kind: "LINK",
    link: "/s/raj/my-trip",
    reasons: [
        { reason: "PHISHING", reports: 3 },
        { reason: "OTHER", reports: 1 },
    ],
    lastReportAt: new Date().toISOString(),
};

const page = (items: ReportCase[], nextCursor: string | null = null) => ({
    status: 200,
    body: { items, nextCursor },
});

function openReports() {
    render(<ReportsScreen />, { wrapper: QueryProvider });

    return userEvent.setup();
}

test("shows one row for each reported link, the new ones first", async () => {
    const requests = fakeBackend(page([someCase]));
    openReports();

    const link = await screen.findByRole("link", { name: "/s/raj/my-trip" });
    // It leads to our own page about it, never to the reported link itself.
    expect(link).toHaveAttribute("href", "/admin/reports/case-1");

    const row = within(screen.getByRole("list"));
    expect(row.getByText("Phishing (3), Something else")).toBeVisible();
    expect(row.getByText("4 reports")).toBeVisible();
    expect(row.getByText("just now")).toBeVisible();

    expect(requests[0].path).toBe("/admin/report-cases?status=NEW");
    expect(
        screen.getByRole("link", { name: "Reported links" }),
    ).toHaveAttribute("aria-current", "page");
    expect(screen.getByRole("link", { name: "Feedback" })).not.toHaveAttribute(
        "aria-current",
    );
});

test("filters by status, and says when nothing is there", async () => {
    const requests = fakeBackend(page([]), page([someCase]));
    const user = openReports();

    expect(
        await screen.findByText(/Nobody reported anything new/),
    ).toBeVisible();
    await user.click(screen.getByRole("radio", { name: "Resolved" }));

    expect(await screen.findByText("/s/raj/my-trip")).toBeVisible();
    expect(requests[1].path).toBe("/admin/report-cases?status=RESOLVED");
});

test("loads older reports", async () => {
    const requests = fakeBackend(
        page([someCase], "cursor-1"),
        page([{ ...someCase, id: "case-2", link: "/s/k7m2xq9r" }]),
    );
    const user = openReports();

    await user.click(await screen.findByRole("button", { name: "Show older" }));

    expect(await screen.findByText("/s/k7m2xq9r")).toBeVisible();
    expect(screen.getByText("That is everything.")).toBeVisible();
    expect(requests[1].path).toBe(
        "/admin/report-cases?status=NEW&cursor=cursor-1",
    );
});

test("after a problem, the admin can try again", async () => {
    const detail = "Something went wrong on our side.";
    fakeBackend(
        { status: 400, body: { code: "BAD_REQUEST", detail } },
        page([someCase]),
    );
    const user = openReports();

    expect(await screen.findByText(detail)).toBeVisible();
    await user.click(screen.getByRole("button", { name: "Try again" }));

    expect(await screen.findByText("/s/raj/my-trip")).toBeVisible();
});
