import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { fakeBackend } from "@/test/fake-backend";
import { SaveButton } from "./save-button";
import { SaveWantedCopy } from "./save-wanted-copy";
import { forgetWantedCopy, rememberWantedCopy } from "./wanted-copy";

vi.mock("next/link", () => import("@/test/next-link"));

const saved = {
    status: 201,
    body: {
        kind: "COLLECTION",
        id: "copy-1",
        leftOut: [
            { name: "Film.mp4", reason: "NO_SPACE" },
            { name: null, reason: "PROTECTED" },
        ],
    },
};
const noLogin = {
    status: 401,
    body: { code: "LOGIN_REQUIRED", detail: "Please log in." },
};

afterEach(forgetWantedCopy);

async function clickSave() {
    render(<SaveButton source={{ visitKey: "visit-1" }} name="Trip" />, {
        wrapper: QueryProvider,
    });
    await userEvent
        .setup()
        .click(screen.getByRole("button", { name: "Save to my VeryPlace" }));
}

const openDashboard = () =>
    render(<SaveWantedCopy />, { wrapper: QueryProvider });

test("says where the copy is, and what did not come along", async () => {
    const requests = fakeBackend(saved);
    await clickSave();

    expect(
        await screen.findByRole("heading", { name: "Saved: Trip" }),
    ).toBeVisible();
    expect(screen.getByText("2 things did not come along")).toBeVisible();
    expect(screen.getAllByRole("listitem").map((li) => li.textContent)).toEqual(
        [
            "Film.mp4: you do not have enough space for this file",
            "Something protected: it has a password, or it is closed",
        ],
    );
    expect(screen.getByRole("link", { name: "Open it" })).toHaveAttribute(
        "href",
        "/collections/copy-1",
    );
    expect(requests[0].path).toBe("/saved-copies/from-link");
});

test("without an account, the copy is there after the login", async () => {
    const requests = fakeBackend(noLogin, saved);
    await clickSave();

    expect(
        await screen.findByRole("link", { name: "Create account" }),
    ).toHaveAttribute("href", "/signup");

    const dashboard = openDashboard();
    expect(
        await screen.findByRole("heading", { name: "Saved: Trip" }),
    ).toBeInTheDocument();
    expect(requests).toHaveLength(2);

    // Only one time.
    dashboard.unmount();
    openDashboard();
    expect(screen.queryByText(/Trip/, { selector: "h2" })).toBeNull();
    expect(requests).toHaveLength(2);
});

test("asks for the link once more when the visit was too long ago", async () => {
    rememberWantedCopy({ visitKey: "visit-1", name: "Trip" });
    fakeBackend({
        status: 410,
        body: { code: "VISIT_ENDED", detail: "Open the link again." },
    });
    openDashboard();

    expect(
        await screen.findByRole("link", { name: "Open the link" }),
    ).toHaveAttribute("href", window.location.pathname);
});
