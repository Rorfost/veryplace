import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test, vi } from "vitest";
import { Field, FieldDescription, FieldError, FieldLabel } from "./field";
import { PasswordInput } from "./password-input";

function PasswordField({ error }: { error?: string }) {
    return (
        <Field invalid={Boolean(error)}>
            <FieldLabel>Password</FieldLabel>
            <PasswordInput autoComplete="new-password" />
            <FieldDescription>Use at least 6 characters.</FieldDescription>
            <FieldError>{error}</FieldError>
        </Field>
    );
}

test("the password is hidden until the user asks to see it", async () => {
    const user = userEvent.setup();
    render(<PasswordField />);
    const input = screen.getByLabelText("Password");

    await user.type(input, "blue river");
    expect(input).toHaveAttribute("type", "password");

    await user.click(screen.getByRole("button", { name: "Show password" }));
    expect(input).toHaveAttribute("type", "text");
    expect(input).toHaveValue("blue river");

    await user.click(screen.getByRole("button", { name: "Hide password" }));
    expect(input).toHaveAttribute("type", "password");
});

test("the browser never checks the spelling of a password", () => {
    render(<PasswordField />);

    expect(screen.getByLabelText("Password")).toHaveAttribute(
        "spellcheck",
        "false",
    );
});

test("the button does not send the form", async () => {
    const user = userEvent.setup();
    const onSubmit = vi.fn((event: React.FormEvent) => event.preventDefault());
    render(
        <form onSubmit={onSubmit}>
            <PasswordField />
        </form>,
    );

    await user.click(screen.getByRole("button", { name: "Show password" }));

    expect(onSubmit).not.toHaveBeenCalled();
});

test("it works inside a field with help text and an error", () => {
    render(<PasswordField error="The password is too short." />);
    const input = screen.getByLabelText("Password");

    expect(input).toHaveAttribute("aria-invalid", "true");
    expect(input).toHaveAccessibleDescription(
        "Use at least 6 characters. The password is too short.",
    );
});

test("the page can follow whether the password is visible", async () => {
    const user = userEvent.setup();
    const onVisibilityChange = vi.fn();

    render(
        <PasswordInput
            aria-label="Password"
            onVisibilityChange={onVisibilityChange}
        />,
    );

    await user.click(screen.getByRole("button", { name: "Show password" }));
    await user.click(screen.getByRole("button", { name: "Hide password" }));

    expect(onVisibilityChange.mock.calls).toEqual([[true], [false]]);
});
