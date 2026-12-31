import { act, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, expect, test } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { fakeBackend } from "@/test/fake-backend";
import { fillIn } from "@/test/fill-in";
import { lockSecret } from "../secret-lock";
import { SharedItemScreen } from "./shared-item-screen";

const SECRET = "Wi-Fi: mango-2026!\n<b>PIN</b> 4711";
const secret = {
    kind: "SECRET",
    needsPassword: false,
    hasOpenLimit: true,
    collects: false,
    website: null,
    targetUrl: null,
    opensAt: null,
    preview: null,
    file: null,
} as const;

afterEach(() => void (window.location.hash = ""));

/** Puts the key into the address of the page, like a link that somebody opens. */
function putInAddress(key: string) {
    window.location.hash = key;
    window.dispatchEvent(new HashChangeEvent("hashchange"));
}

function openPage(item: { needsPassword: boolean } = secret) {
    render(
        <SharedItemScreen
            link={{ code: "k7m2xq9rk7m2xq9rk7m2xq" }}
            item={{ ...secret, ...item }}
        />,
        { wrapper: QueryProvider },
    );

    return userEvent.setup();
}

const heading = (name: string) => screen.findByRole("heading", { name });
const openButton = () => screen.getByRole("button", { name: "Open secret" });
const answerWith = (encryptedText: string) => ({
    status: 200,
    body: { targetUrl: null, text: null, encryptedText },
});

test("a secret opens after a click, and the server never gets the key", async () => {
    const { encryptedText, key } = await lockSecret(SECRET);
    const requests = fakeBackend(answerWith(encryptedText));
    putInAddress(key);
    const user = openPage();

    expect(await heading("This secret is ready to open")).toBeVisible();
    expect(screen.getByText(/only one time/)).toBeVisible();
    expect(requests).toEqual([]);

    await user.click(openButton());

    expect(await heading("Your secret")).toHaveFocus();
    expect(screen.getByText(/Wi-Fi/).textContent).toBe(SECRET);
    expect(screen.getByText(/Wi-Fi/)).toHaveAttribute("translate", "no");
    expect(screen.getByText(/VeryPlace has deleted it/)).toBeVisible();

    await user.click(screen.getByRole("button", { name: "Copy secret" }));
    expect(await navigator.clipboard.readText()).toBe(SECRET);

    expect(requests).toEqual([
        { path: "/shared-items/k7m2xq9rk7m2xq9rk7m2xq/opens", body: {} },
    ]);
});

test("a secret can need a password too", async () => {
    const { encryptedText, key } = await lockSecret(SECRET);
    const requests = fakeBackend(answerWith(encryptedText));
    putInAddress(key);
    const user = openPage({ needsPassword: true });

    expect(await heading("This secret needs a password")).toBeVisible();
    expect(screen.getByText(/only one time/)).toBeVisible();

    await fillIn(user, "Password", "goa 2026");
    await user.click(openButton());

    expect(await heading("Your secret")).toBeVisible();
    expect(requests[0].body).toEqual({ password: "goa 2026" });
});

test.each(["", "only-a-part-of-the-key"])(
    "a link with the end %j does not use up the secret",
    async (end) => {
        const { encryptedText, key } = await lockSecret(SECRET);
        const requests = fakeBackend(answerWith(encryptedText));
        putInAddress(end);
        const user = openPage();

        expect(await heading("This link is not complete")).toBeVisible();
        expect(screen.queryByRole("button", { name: /Open/ })).toBeNull();
        expect(requests).toEqual([]);

        // The visitor puts the whole link into the address bar. The page does not load again.
        act(() => putInAddress(key));
        await user.click(openButton());

        expect(await heading("Your secret")).toBeVisible();
    },
);

test("after a wrong key, the right one still shows the secret", async () => {
    const { encryptedText, key } = await lockSecret(SECRET);
    const other = await lockSecret("Another secret");
    fakeBackend(answerWith(encryptedText));
    putInAddress(other.key);
    const user = openPage();

    await user.click(openButton());
    expect(await heading("The key in this link is wrong")).toHaveFocus();

    act(() => putInAddress(key));

    expect(await heading("Your secret")).toBeVisible();
    expect(screen.getByText(/Wi-Fi/).textContent).toBe(SECRET);
});

test("warns when somebody else was faster", async () => {
    const { key } = await lockSecret(SECRET);
    fakeBackend({
        status: 410,
        body: { code: "SECRET_ALREADY_OPENED", detail: "Gone." },
    });
    putInAddress(key);
    const user = openPage();

    await user.click(openButton());

    expect(await heading("This secret was already opened")).toHaveFocus();
    expect(screen.getByText(/If that was not you/)).toBeVisible();
});
