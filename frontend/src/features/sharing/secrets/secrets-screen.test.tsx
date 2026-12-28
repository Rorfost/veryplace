import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { fakeBackend } from "@/test/fake-backend";
import type { Secret } from "./queries";
import { SecretsScreen } from "./secrets-screen";

const soon = new Date(Date.now() + 60_000).toISOString();

const secret = (changes: Partial<Secret> = {}): Secret => ({
    id: "1",
    url: "https://veryplace.example/s/k7m2xq9r",
    label: "Door code",
    status: "ACTIVE",
    blockReason: null,
    expiresAt: soon,
    hasPassword: false,
    openedAt: null,
    createdAt: "2027-01-03T10:00:00Z",
    ...changes,
});

const page = (items: Secret[]) => ({
    status: 200,
    body: { items, nextCursor: null },
});

function openSecrets() {
    render(<SecretsScreen />, { wrapper: QueryProvider });

    return userEvent.setup();
}

test("says what happened with each secret", async () => {
    fakeBackend(
        page([
            secret({ id: "1", expiresAt: "2030-06-05T10:00:00Z" }),
            secret({
                id: "2",
                label: null,
                status: "USED_UP",
                openedAt: "2020-03-01T10:05:00",
            }),
            secret({ id: "3", status: "EXPIRED" }),
            secret({ id: "4", status: "BLOCKED", blockReason: "SPAM" }),
        ]),
    );
    openSecrets();

    const [waiting, opened, expired, blocked] =
        await screen.findAllByRole("listitem");

    expect(waiting).toHaveTextContent(
        "Door codeNot opened yet. Works until 5 June 2030.",
    );
    expect(opened).toHaveTextContent(
        "Secret without a labelOpened 1 March 2020 at 10:05",
    );
    expect(expired).toHaveTextContent("Expired. Nobody opened it.");
    expect(blocked).toHaveTextContent("Blocked by VeryPlace");
    expect(within(blocked).queryByRole("button")).toBeNull();
    expect(
        screen.getByText(
            "A secret leaves this list 30 days after it was opened or expired.",
        ),
    ).toBeVisible();

    // The link without its key opens nothing, so it is not here.
    expect(screen.queryByText(/k7m2xq9r/)).toBeNull();
});

test("deletes a secret after a question", async () => {
    const requests = fakeBackend(page([secret()]), { status: 204 }, page([]));
    const user = openSecrets();

    await user.click(
        await screen.findByRole("button", { name: "Delete Door code" }),
    );
    const dialog = await screen.findByRole("alertdialog");
    expect(dialog).toHaveTextContent("Nobody has opened it yet");

    await user.click(
        within(dialog).getByRole("button", { name: "Delete secret" }),
    );

    expect(
        await screen.findByRole("link", { name: "New secret" }),
    ).toHaveAttribute("href", "/secrets/new");
    expect(requests[1].path).toBe("/secrets/1");
    await waitFor(() =>
        expect(
            screen.getByRole("region", { name: "Your secrets" }),
        ).toHaveFocus(),
    );
});

test("can try again when the secrets do not load", async () => {
    fakeBackend(
        { status: 400, body: { code: "BAD_REQUEST", detail: "No." } },
        page([secret()]),
    );
    const user = openSecrets();

    expect(
        await screen.findByText("We could not load your secrets"),
    ).toBeVisible();
    await user.click(screen.getByRole("button", { name: "Try again" }));

    expect(await screen.findByRole("listitem")).toBeVisible();
});
