import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test } from "vitest";
import { AuthFrame } from "./auth-frame";

function openFrame(leafUp?: string) {
    const { container } = render(
        <AuthFrame
            side="left"
            words="Welcome back"
            text="Everything is here."
            leaves={[
                { name: "note", thing: "N", isFilled: false },
                { name: "task", thing: "T", isFilled: false },
                { name: "email", thing: "E", isFilled: false },
                { name: "password", thing: "P", isFilled: false },
            ]}
            leafUp={leafUp}
        >
            <input name="email" aria-label="Email" />
            <input name="password" aria-label="Password" />
            <button type="button">Log in</button>
        </AuthFrame>,
    );

    return {
        user: userEvent.setup(),
        leavesUp: () =>
            [...container.querySelectorAll('[data-up="true"]')].map(
                ({ textContent }) => textContent,
            ),
    };
}

test("the leaf of the field in use stands out of the fan", async () => {
    const { user, leavesUp } = openFrame();

    expect(leavesUp()).toEqual([]);

    await user.click(screen.getByLabelText("Email"));
    expect(leavesUp()).toEqual(["E"]);

    await user.tab();
    expect(leavesUp()).toEqual(["P"]);

    await user.tab();
    expect(leavesUp()).toEqual([]);
});

test("a page can let one leaf stand out while no field is in use", async () => {
    const { user, leavesUp } = openFrame("email");

    expect(leavesUp()).toEqual(["E"]);

    await user.click(screen.getByLabelText("Password"));
    expect(leavesUp()).toEqual(["P"]);
});
