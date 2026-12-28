import { act, render, waitFor } from "@testing-library/react";
import { afterEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { chooseTheme, readUnsavedTheme, type Theme } from "@/lib/theme";
import { AccountTheme } from "./account-theme";

const page = document.documentElement;

afterEach(() => vi.unstubAllGlobals());

type Request = { method: string; theme?: Theme };

/** An account that remembers its theme, as the real backend does. */
function accountWith(theme: Theme | null) {
    const account = { theme, isOffline: false, requests: [] as Request[] };

    document.cookie = "XSRF-TOKEN=token; path=/";
    vi.stubGlobal(
        "fetch",
        vi.fn(async (_: string, { method, body }: RequestInit) => {
            const sent = body ? JSON.parse(String(body)) : {};
            account.requests.push({ method: method!, ...sent });

            if (account.isOffline) {
                throw new TypeError("Failed to fetch");
            }

            account.theme = sent.theme ?? account.theme;

            return Response.json({ theme: account.theme });
        }),
    );

    return account;
}

/** An account that answers only when the test says so. */
function slowAccount() {
    const requests: { method: string; answer: (theme: Theme) => void }[] = [];

    document.cookie = "XSRF-TOKEN=token; path=/";
    vi.stubGlobal(
        "fetch",
        vi.fn(
            (_: string, { method, signal }: RequestInit) =>
                new Promise<Response>((resolve, reject) => {
                    signal?.addEventListener("abort", () =>
                        reject(new DOMException("Cancelled", "AbortError")),
                    );

                    requests.push({
                        method: method!,
                        answer: (theme) => resolve(Response.json({ theme })),
                    });
                }),
        ),
    );

    return requests;
}

const openApp = () => render(<AccountTheme />, { wrapper: QueryProvider });

const comeBackToTheTab = () =>
    act(async () => void window.dispatchEvent(new Event("visibilitychange")));

/** Nothing on the page shows that an answer has arrived, so wait a moment. */
const waitAMoment = () =>
    act(() => new Promise((resolve) => setTimeout(resolve, 100)));

test("a new device gets the theme of the account", async () => {
    const account = accountWith("dark");

    openApp();

    await waitFor(() => expect(page).toHaveClass("dark"));
    expect(account.requests).toEqual([{ method: "GET" }]);
});

test("without a choice in the account, the page stays as it is", async () => {
    const account = accountWith(null);

    openApp();
    await waitAMoment();

    expect(page).not.toHaveClass("dark");
    expect(page).not.toHaveAttribute("data-theme");
    expect(account.requests).toEqual([{ method: "GET" }]);
});

test("a choice from before the login goes to the account", async () => {
    const account = accountWith("light");
    chooseTheme("dark");

    openApp();

    await waitFor(() => expect(account.theme).toBe("dark"));
    await waitFor(() => expect(readUnsavedTheme()).toBeUndefined());
    expect(page).toHaveClass("dark");
});

test("every theme button saves in the account", async () => {
    const account = accountWith("light");
    openApp();
    await waitAMoment();

    act(() => chooseTheme("dark"));

    await waitFor(() => expect(readUnsavedTheme()).toBeUndefined());
    expect(account.theme).toBe("dark");
    expect(page).toHaveClass("dark");
    expect(account.requests).toEqual([
        { method: "GET" },
        { method: "PATCH", theme: "dark" },
    ]);
});

test("after fast changes, the last one stays", async () => {
    const account = accountWith(null);
    openApp();
    await waitAMoment();

    act(() => {
        chooseTheme("dark");
        chooseTheme("light");
        chooseTheme("dark");
        chooseTheme("light");
    });

    await waitFor(() => expect(readUnsavedTheme()).toBeUndefined());
    await waitAMoment();

    expect(account.theme).toBe("light");
    expect(page).not.toHaveClass("dark");
    expect(
        account.requests.filter(({ method }) => method === "PATCH"),
    ).toHaveLength(4);
});

test("a choice without internet stays here, and is saved later", async () => {
    const account = accountWith("light");
    openApp();
    await waitAMoment();

    account.isOffline = true;
    act(() => chooseTheme("dark"));
    await waitAMoment();
    expect(account.theme).toBe("light");
    expect(page).toHaveClass("dark");

    account.isOffline = false;
    await comeBackToTheTab();

    await waitFor(() => expect(account.theme).toBe("dark"));
    expect(page).toHaveClass("dark");
});

test("a change on another device shows when the user comes back", async () => {
    const account = accountWith("light");
    openApp();
    await waitAMoment();

    account.theme = "dark";
    await comeBackToTheTab();

    await waitFor(() => expect(page).toHaveClass("dark"));
});

test("an older answer does not bring back the old theme", async () => {
    const requests = slowAccount();
    openApp();

    act(() => chooseTheme("dark"));
    await waitFor(() => expect(requests).toHaveLength(2));
    const [settings, save] = requests;

    save.answer("dark");
    await waitFor(() => expect(readUnsavedTheme()).toBeUndefined());
    settings.answer("light");
    await waitAMoment();

    expect(page).toHaveClass("dark");
    expect(requests).toHaveLength(2);
});

test("an answer during a save does not start a second one", async () => {
    const requests = slowAccount();
    openApp();

    act(() => chooseTheme("dark"));
    await waitFor(() => expect(requests).toHaveLength(2));
    const [settings, save] = requests;

    settings.answer("light");
    await waitAMoment();
    expect(page).toHaveClass("dark");

    save.answer("dark");
    await waitFor(() => expect(readUnsavedTheme()).toBeUndefined());

    expect(requests.map(({ method }) => method)).toEqual(["GET", "PATCH"]);
});
