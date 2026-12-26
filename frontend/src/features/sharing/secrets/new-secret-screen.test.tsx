import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { fakeBackend } from "@/test/fake-backend";
import { fillIn } from "@/test/fill-in";
import { unlockSecret } from "../secret-lock";
import { NewSecretScreen } from "./new-secret-screen";
import type { Secret } from "./queries";

const DAY = 24 * 60 * 60 * 1000;

const saved: Secret = {
    id: "1",
    url: "https://veryplace.example/s/k7m2xq9rk7m2xq9rk7m2x",
    label: null,
    status: "ACTIVE",
    blockReason: null,
    expiresAt: "2027-01-10T10:00:00Z",
    hasPassword: false,
    openedAt: null,
    createdAt: "2027-01-03T10:00:00Z",
};

function openPage() {
    render(<NewSecretScreen />, { wrapper: QueryProvider });

    return userEvent.setup();
}

const press = (name: string) => screen.getByRole("button", { name });

test("locks the secret, and only the link has the key", async () => {
    const requests = fakeBackend({ status: 201, body: saved });
    const user = openPage();

    await fillIn(user, "Your secret", " goa-2026 ");
    await user.click(press("Create secret link"));

    expect(await screen.findByText("Your secret link is ready")).toBeVisible();
    expect(screen.getByText(/nobody can show it to you again/)).toBeVisible();
    expect(press("Copy link")).toHaveFocus();

    await user.click(press("Copy link"));
    const link = await navigator.clipboard.readText();
    const [address, key] = link.split("#");
    expect(address).toBe(saved.url);

    const sent = requests[0].body as Record<string, string>;
    expect(Object.keys(sent).sort()).toEqual(["encryptedText", "expiresAt"]);
    expect(JSON.stringify(requests)).not.toContain(key);
    expect(JSON.stringify(requests)).not.toContain("goa-2026");
    expect(await unlockSecret(sent.encryptedText, key)).toBe(" goa-2026 ");

    // Without another choice, it works for seven days.
    const lifetime = new Date(sent.expiresAt).getTime() - Date.now();
    expect(lifetime / DAY).toBeCloseTo(7, 2);

    // The key is nowhere else in the browser.
    expect(window.location.href).not.toContain(key);
    expect(JSON.stringify({ ...localStorage })).not.toContain(key);
});

test("sends the label and the password", async () => {
    const requests = fakeBackend({ status: 201, body: saved });
    const user = openPage();

    await fillIn(user, "Your secret", "1234");
    await fillIn(user, "Label", "Door code");
    await fillIn(user, "Password", "goa 2026");
    await user.click(screen.getByRole("radio", { name: "1 hour" }));
    await user.click(press("Create secret link"));

    await screen.findByText("Your secret link is ready");
    expect(requests[0].body).toMatchObject({
        label: "Door code",
        password: "goa 2026",
    });
});

test("a secret cannot work forever, and has no name and no open limit", () => {
    openPage();

    expect(screen.getByRole("radio", { name: "7 days" })).toBeChecked();
    expect(screen.queryByRole("radio", { name: "Always" })).toBeNull();
    expect(screen.queryByLabelText("Name")).toBeNull();
    expect(screen.queryByLabelText("Open limit")).toBeNull();
});

test("the old secret and its link are gone after Create another", async () => {
    fakeBackend({ status: 201, body: saved });
    const user = openPage();

    await fillIn(user, "Your secret", "1234");
    await user.click(press("Create secret link"));
    await screen.findByText("Your secret link is ready");
    await user.click(press("Create another"));

    expect(screen.getByLabelText("Your secret")).toHaveValue("");
    expect(screen.getByLabelText("Your secret")).toHaveFocus();
    expect(screen.queryByText(/k7m2xq9r/)).toBeNull();
});

test("shows a problem and keeps the secret", async () => {
    const requests = fakeBackend(
        {
            status: 400,
            body: {
                code: "INVALID_SECRET_END_DATE",
                detail: "Choose an end date in the next 30 days.",
            },
        },
        "no connection",
    );
    const user = openPage();

    await user.click(press("Create secret link"));
    expect(await screen.findByText("Enter your secret.")).toBeVisible();
    expect(requests).toHaveLength(0);

    await fillIn(user, "Your secret", "1234");
    await user.click(press("Create secret link"));
    expect(
        await screen.findByText("Choose an end date in the next 30 days."),
    ).toBeVisible();

    await user.click(press("Create secret link"));
    expect(await screen.findByRole("alert")).toBeVisible();
    expect(screen.getByLabelText("Your secret")).toHaveValue("1234");
});
