import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { usePathname } from "next/navigation";
import { expect, test, vi } from "vitest";
import { PageError } from "./page-error";

vi.mock("next/navigation", () => ({ usePathname: vi.fn() }));

function showErrorOn(address: string) {
    vi.mocked(usePathname).mockReturnValue(address);
    const retry = vi.fn();

    render(
        <PageError
            retry={retry}
            otherPage={{ address: "/dashboard", name: "start page" }}
        />,
    );

    return retry;
}

test("says that the page did not open, and tries again", async () => {
    const retry = showErrorOn("/notes");

    expect(
        screen.getByRole("heading", { name: "This page did not open" }),
    ).toBeVisible();

    await userEvent.click(screen.getByRole("button", { name: "Try again" }));

    expect(retry).toHaveBeenCalledOnce();
});

test("offers another page, but not the one that just failed", () => {
    showErrorOn("/notes");

    expect(
        screen.getByRole("link", { name: "Go to the start page" }),
    ).toHaveAttribute("href", "/dashboard");
});

test("offers no other page when that page itself failed", () => {
    showErrorOn("/dashboard");

    expect(screen.queryByRole("link")).not.toBeInTheDocument();
});
