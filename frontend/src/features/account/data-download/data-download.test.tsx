import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { LoginWatcher } from "@/features/account/session/login-watcher";
import { startDownload } from "@/lib/start-download";
import { asha } from "@/test/asha";
import { fakeBackend } from "@/test/fake-backend";
import { DataDownload } from "./data-download";

vi.mock("@/lib/start-download");

const ADDRESS = "/api/v1/accounts/me/export";

beforeEach(() => vi.mocked(startDownload).mockReset());

function openSection(hasPassword = true) {
    render(
        <LoginWatcher account={{ ...asha, hasPassword }}>
            <DataDownload />
        </LoginWatcher>,
        { wrapper: QueryProvider },
    );

    return userEvent.setup();
}

const button = (name: string) => screen.getByRole("button", { name });

const confirmed = {
    status: 200,
    body: { downloadableUntil: new Date().toISOString() },
};

test("starts the download after the password", async () => {
    const requests = fakeBackend(confirmed);
    const user = openSection();

    await user.click(button("Download my data"));
    expect(screen.getByLabelText("Current password")).toHaveFocus();
    await user.type(screen.getByLabelText("Current password"), "secret");
    await user.click(button("Download"));

    expect(await screen.findByText("Your download starts now")).toBeVisible();
    expect(startDownload).toHaveBeenCalledExactlyOnceWith(ADDRESS);
    expect(requests).toEqual([
        { path: "/accounts/me/export", body: { currentPassword: "secret" } },
    ]);

    // For a browser that stops a download without a click.
    const again = screen.getByRole("link", { name: "Download again" });
    expect(again).toHaveAttribute("href", ADDRESS);
    expect(again).toHaveAttribute("download");
});

test("asks for the username when there is no password", async () => {
    const requests = fakeBackend(confirmed);
    const user = openSection(false);

    await user.click(button("Download my data"));
    await user.click(button("Download"));
    expect(screen.getByText("Type your username.")).toBeVisible();

    await user.type(screen.getByLabelText("Your username"), "asha");
    await user.click(button("Download"));

    expect(await screen.findByText("Your download starts now")).toBeVisible();
    expect(requests[0].body).toEqual({ username: "asha" });
});

test("starts nothing after a wrong password", async () => {
    fakeBackend({
        status: 400,
        body: { code: "WRONG_CURRENT_PASSWORD", detail: "This is not right." },
    });
    const user = openSection();

    await user.click(button("Download my data"));
    await user.type(screen.getByLabelText("Current password"), "wrong one");
    await user.click(button("Download"));

    expect(await screen.findByText("This is not right.")).toBeVisible();
    expect(screen.getByLabelText("Current password")).toHaveFocus();
    expect(startDownload).not.toHaveBeenCalled();
});

test("says when it was too often", async () => {
    fakeBackend({
        status: 429,
        body: { code: "TOO_MANY_REQUESTS", detail: "Try again tomorrow." },
    });
    const user = openSection();

    await user.click(button("Download my data"));
    await user.type(screen.getByLabelText("Current password"), "secret");
    await user.click(button("Download"));

    expect(await screen.findByRole("alert")).toHaveTextContent(
        "Try again tomorrow.",
    );
    expect(startDownload).not.toHaveBeenCalled();
});

test("Cancel gives the focus back to the button", async () => {
    fakeBackend();
    const user = openSection();

    await user.click(button("Download my data"));
    await user.click(button("Cancel"));

    expect(button("Download my data")).toHaveFocus();
});
