import { act, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test } from "vitest";
import { api } from "@/lib/api-client";
import { withIds } from "@/lib/api-path";
import { keepRequestsForWatcher } from "@/lib/request-log";
import { fakeBackend } from "@/test/fake-backend";
import XRayPanel from "./x-ray-panel";

test("shows each request of the page, and leads to its guide", async () => {
    fakeBackend(
        { status: 200, body: {} },
        { status: 404, body: { code: "NOTE_NOT_FOUND", detail: "Gone" } },
        "no connection",
    );
    render(<XRayPanel />);
    expect(screen.getByText("0 requests")).toBeVisible();

    await act(async () => {
        await api.get("/accounts/me");
        await api
            .get(withIds("/notes/{noteId}", { noteId: "1" }))
            .catch(() => {});
        await api.get("/tags").catch(() => {});
    });

    expect(screen.getByText("3 requests")).toBeVisible();
    expect(
        screen.getByRole("link", { name: /^200\s*GET \/accounts\/me/ }),
    ).toHaveAttribute("href", "/developers/api?find=GET%20%2Faccounts%2Fme");
    expect(screen.getByRole("link", { name: /^404\s*GET/ })).toBeVisible();
    expect(screen.getByRole("link", { name: /^None\s*GET/ })).toBeVisible();

    await userEvent.click(
        screen.getByRole("button", { name: "Empty the list" }),
    );
    expect(screen.queryByRole("link")).toBeNull();
});

test("also shows what the page asked before X-ray was there", async () => {
    fakeBackend({ status: 200, body: {} });
    keepRequestsForWatcher();
    await api.get("/dashboard");

    render(<XRayPanel />);

    expect(await screen.findByText("1 request")).toBeVisible();
});
