import { act, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { hydrateRoot } from "react-dom/client";
import { renderToString } from "react-dom/server";
import { afterEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { holdEarlySubmitScript } from "@/lib/early-submit";
import { usualAccount } from "@/test/asha";
import { fakeBackend } from "@/test/fake-backend";
import { LoginScreen } from "./login/login-screen";
import { ProfileScreen } from "./profile/profile-screen";
import { LoginWatcher } from "./session/login-watcher";
import { SignUpScreen } from "./sign-up/sign-up-screen";

vi.mock("next/navigation", () => ({ useRouter: () => ({ push: vi.fn() }) }));

/* On a slow connection, the user sees a form before React can handle it. */

const pages = [
    { name: "login", page: <LoginScreen />, button: "Log in" },
    { name: "sign-up", page: <SignUpScreen />, button: "Create account" },
];

const asha = {
    id: "1",
    name: "Asha",
    email: "asha@example.com",
    username: "asha_k",
    hasPassword: true,
    ...usualAccount,
};

const profile = (
    <QueryProvider>
        <LoginWatcher account={asha}>
            <ProfileScreen />
        </LoginWatcher>
    </QueryProvider>
);

afterEach(() => document.body.replaceChildren());

function showWithoutReact(page: React.ReactNode) {
    const container = document.createElement("div");
    container.innerHTML = renderToString(page);
    document.body.append(container);

    return container;
}

test.each(pages)(
    "$name: an early submit does not put the password in the address",
    ({ page }) => {
        const container = showWithoutReact(
            <QueryProvider>{page}</QueryProvider>,
        );

        expect(container.querySelector("form")?.method).toBe("post");
    },
);

test.each(pages)(
    "$name: what the user typed early is sent",
    async ({ page, button }) => {
        const requests = fakeBackend({ status: 204 });
        const content = <QueryProvider>{page}</QueryProvider>;
        const container = showWithoutReact(content);

        for (const input of container.querySelectorAll("input")) {
            input.value =
                input.name === "email" ? "asha@example.com" : "blue river";
        }

        const root = await act(async () => hydrateRoot(container, content));
        await userEvent.click(screen.getByRole("button", { name: button }));

        await waitFor(() => expect(requests).toHaveLength(1));
        expect(requests[0].body).toMatchObject({
            email: "asha@example.com",
            password: "blue river",
        });

        act(() => root.unmount());
    },
);

test("a form that is sent early waits until the page is ready", async () => {
    new Function(holdEarlySubmitScript)();

    const requests = fakeBackend({ status: 204 });
    const content = (
        <QueryProvider>
            <LoginScreen />
        </QueryProvider>
    );
    const container = showWithoutReact(content);

    for (const input of container.querySelectorAll("input")) {
        input.value =
            input.name === "email" ? "asha@example.com" : "blue river";
    }

    const form = container.querySelector("form")!;
    const early = new Event("submit", { bubbles: true, cancelable: true });
    form.dispatchEvent(early);
    // Without this, the browser opens the page again, and the form is empty.
    expect(early.defaultPrevented).toBe(true);

    const root = await act(async () => hydrateRoot(container, content));

    await waitFor(() => expect(requests).toHaveLength(1));
    expect(requests[0].body).toMatchObject({
        email: "asha@example.com",
        password: "blue river",
    });

    act(() => root.unmount());
});

test("profile: the name and the username are there from the start", () => {
    showWithoutReact(profile);

    expect(screen.getByLabelText("Name")).toHaveValue("Asha");
    expect(screen.getByLabelText("Username")).toHaveValue("asha_k");
});

test("profile: what the user typed early stays, and can be saved", async () => {
    const requests = fakeBackend(
        { status: 200, body: {} },
        { status: 200, body: { ...asha, name: "Asha Rao" } },
    );
    const container = showWithoutReact(profile);
    const early = container.querySelector<HTMLInputElement>("[name=name]")!;
    early.value = "Asha Rao";

    const root = await act(async () => hydrateRoot(container, profile));
    expect(early).toHaveValue("Asha Rao");

    await userEvent.click(screen.getByRole("button", { name: "Save name" }));

    await waitFor(() =>
        expect(requests).toContainEqual({
            path: "/accounts/me",
            body: { name: "Asha Rao" },
        }),
    );

    act(() => root.unmount());
});
