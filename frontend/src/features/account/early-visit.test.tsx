import { act, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { hydrateRoot } from "react-dom/client";
import { renderToString } from "react-dom/server";
import { afterEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { fakeBackend } from "@/test/fake-backend";
import { LoginScreen } from "./login/login-screen";
import { SignUpScreen } from "./sign-up/sign-up-screen";

vi.mock("next/navigation", () => ({ useRouter: () => ({ push: vi.fn() }) }));

/* On a slow connection, the user sees a form before React can handle it. */

const pages = [
    { name: "login", page: <LoginScreen />, button: "Log in" },
    { name: "sign-up", page: <SignUpScreen />, button: "Create account" },
];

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
