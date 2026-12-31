import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { StopFollowingScreen } from "./stop-following-screen";

afterEach(() => window.history.replaceState(null, "", "/"));

test("the link in an email stops the emails, and an error can be tried again", async () => {
    const answers = [
        Response.json(
            { code: "SERVER_ERROR", detail: "Please try again." },
            { status: 500 },
        ),
        new Response(null, { status: 204 }),
    ];
    const send = vi.fn(async () => answers.shift()!);
    vi.stubGlobal("fetch", send);
    document.cookie = "XSRF-TOKEN=token; path=/";
    window.history.replaceState(null, "", "/stop-following#token=abc");

    render(<StopFollowingScreen />, { wrapper: QueryProvider });

    await userEvent.click(
        await screen.findByRole("button", { name: "Try again" }),
    );
    expect(
        await screen.findByRole("heading", {
            name: "You do not follow it anymore",
        }),
    ).toBeVisible();
    expect(send).toHaveBeenLastCalledWith(
        "/api/v1/stopped-follows",
        expect.objectContaining({ body: JSON.stringify({ key: "abc" }) }),
    );
});
