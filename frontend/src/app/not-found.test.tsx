import { act, render, screen } from "@testing-library/react";
import { cookies } from "next/headers";
import { expect, test, vi } from "vitest";
import NotFound from "./not-found";

vi.mock("next/headers", () => ({ cookies: vi.fn() }));

test.each([
    { visitor: "a visitor", hasCookie: false, name: "home page", address: "/" },
    {
        visitor: "a user",
        hasCookie: true,
        name: "start page",
        address: "/dashboard",
    },
])("shows $visitor the way to the $name", async (example) => {
    vi.mocked(cookies).mockResolvedValue({
        has: (name: string) => example.hasCookie && name === "__Host-session",
    } as Awaited<ReturnType<typeof cookies>>);

    await act(async () => void render(<NotFound />));

    expect(
        screen.getByRole("heading", { name: "There is nothing in this place" }),
    ).toBeVisible();
    expect(
        screen.getByRole("link", { name: `Go to the ${example.name}` }),
    ).toHaveAttribute("href", example.address);
});
