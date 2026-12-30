import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { usePathname } from "next/navigation";
import { expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { LoginWatcher } from "@/features/account/session/login-watcher";
import { asha } from "@/test/asha";
import { fakeBackend } from "@/test/fake-backend";
import { AdminShell } from "./admin-shell";

vi.mock("next/navigation", () => ({ usePathname: vi.fn() }));

function openShell(page = "/admin") {
    vi.mocked(usePathname).mockReturnValue(page);

    render(
        <LoginWatcher account={{ ...asha, isAdmin: true }}>
            <AdminShell>
                <h1>My page</h1>
            </AdminShell>
        </LoginWatcher>,
        { wrapper: QueryProvider },
    );
}

test("the menus of the computer and of the phone lead to the same places", () => {
    openShell();

    const overview = screen.getAllByRole("link", { name: "Overview" });
    expect(overview).toHaveLength(2);
    overview.forEach((link) =>
        expect(link).toHaveAttribute("aria-current", "page"),
    );

    const back = screen.getAllByRole("link", { name: "Back to VeryPlace" });
    expect(back).toHaveLength(2);
    back.forEach((link) => expect(link).toHaveAttribute("href", "/dashboard"));

    expect(screen.getAllByRole("button", { name: "Lock" })).toHaveLength(2);
    expect(screen.getByRole("main")).toHaveTextContent("My page");
});

test("the menu marks only the part where the admin is", () => {
    openShell("/admin/reports/feedback/1");

    screen
        .getAllByRole("link", { name: "Reports" })
        .forEach((link) =>
            expect(link).toHaveAttribute("aria-current", "page"),
        );
    screen
        .getAllByRole("link", { name: "Overview" })
        .forEach((link) => expect(link).not.toHaveAttribute("aria-current"));
});

test("the second tab of the start page belongs to it", () => {
    openShell("/admin/numbers");

    screen
        .getAllByRole("link", { name: "Overview" })
        .forEach((link) =>
            expect(link).toHaveAttribute("aria-current", "page"),
        );
});

test("the admin sees when the area could not be locked", async () => {
    fakeBackend("no connection");
    const user = userEvent.setup();
    openShell();

    await user.click(screen.getAllByRole("button", { name: "Lock" })[0]!);

    expect(
        await screen.findByText("The admin area is still open"),
    ).toBeInTheDocument();
});
