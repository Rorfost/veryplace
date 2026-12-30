import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, expect, test } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { fakeBackend } from "@/test/fake-backend";
import { AnnouncementBar } from "./announcement-bar";

const answer = (createdAt: string) => ({
    status: 200,
    body: {
        announcement: {
            kind: "INFO",
            text: "New: collections",
            shownUntil: null,
            createdAt,
        },
    },
});

const open = () => render(<AnnouncementBar />, { wrapper: QueryProvider });

beforeEach(() => localStorage.clear());

test("a closed message stays closed, and a new one shows", async () => {
    fakeBackend(answer("2026-12-01T10:00:00Z"), answer("2026-12-02T10:00:00Z"));
    const first = open();

    await screen.findByText("New: collections");
    await userEvent.click(
        screen.getByRole("button", { name: "Close this message" }),
    );
    expect(screen.queryByText("New: collections")).toBeNull();
    first.unmount();

    open();
    expect(await screen.findByText("New: collections")).toBeVisible();
});
