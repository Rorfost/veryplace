import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { fakeBackend } from "@/test/fake-backend";
import { DatabaseScreen } from "./database-screen";
import type { Database } from "./queries";

vi.mock("next/navigation", () => ({
    usePathname: () => "/admin/system/database",
}));

const MB = 1024 * 1024;

const database: Database = {
    usedBytes: 450 * MB,
    maxBytes: 500 * MB,
    tables: [
        { name: "shared_items", rows: 12_500, bytes: 300 * MB },
        { name: "accounts", rows: 0, bytes: 16 * 1024 },
    ],
};

test("shows how full the database is, and how large each table is", async () => {
    fakeBackend({ status: 200, body: database });
    render(<DatabaseScreen />, { wrapper: QueryProvider });

    const meter = await screen.findByRole("meter", { name: "Database" });
    expect(meter).toHaveAttribute("aria-valuetext", "450 MB of 500 MB, 90%");
    expect(meter).toHaveTextContent("Almost full");

    const cellsOf = (table: string) =>
        within(screen.getByRole("row", { name: new RegExp(`^${table}`) }))
            .getAllByRole("cell")
            .map((cell) => cell.textContent);

    expect(cellsOf("shared_items")).toEqual(["12,500", "300 MB"]);
    expect(cellsOf("accounts")).toEqual(["0", "16 KB"]);
    expect(screen.getByRole("link", { name: "Database" })).toHaveAttribute(
        "aria-current",
        "page",
    );
});

test("after a problem, the admin can try again", async () => {
    fakeBackend(
        { status: 400, body: { code: "BAD_REQUEST", detail: "Not today." } },
        { status: 200, body: database },
    );
    render(<DatabaseScreen />, { wrapper: QueryProvider });

    expect(await screen.findByText("Not today.")).toBeVisible();
    await userEvent
        .setup()
        .click(screen.getByRole("button", { name: "Try again" }));

    expect(await screen.findByRole("meter")).toBeVisible();
});
