import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test, vi } from "vitest";
import { Field, FieldDescription, FieldError, FieldLabel } from "./field";
import { Input } from "./input";

function EmailField({
    error,
    disabled,
}: {
    error?: string;
    disabled?: boolean;
}) {
    return (
        <Field invalid={Boolean(error)} disabled={disabled}>
            <FieldLabel>Email</FieldLabel>
            <Input type="email" />
            <FieldDescription>We send a link to it.</FieldDescription>
            <FieldError>{error}</FieldError>
        </Field>
    );
}

test("the label and the help text belong to the input", () => {
    render(<EmailField />);

    const input = screen.getByLabelText("Email");

    expect(input).toHaveAccessibleDescription("We send a link to it.");
    expect(input).not.toHaveAttribute("aria-invalid", "true");
    expect(screen.queryByRole("alert")).not.toBeInTheDocument();
});

test("a click on the label moves to the input", async () => {
    const user = userEvent.setup();
    render(<EmailField />);

    await user.click(screen.getByText("Email"));

    expect(screen.getByRole("textbox")).toHaveFocus();
});

test("an error is shown, announced and connected to the input", () => {
    const { rerender } = render(<EmailField />);

    rerender(<EmailField error="Enter your email." />);
    const input = screen.getByRole("textbox", { name: "Email" });

    expect(screen.getByRole("alert")).toHaveTextContent("Enter your email.");
    expect(input).toHaveAttribute("aria-invalid", "true");
    expect(input).toHaveAccessibleDescription(
        "We send a link to it. Enter your email.",
    );

    rerender(<EmailField />);

    expect(screen.queryByRole("alert")).not.toBeInTheDocument();
    expect(input).not.toHaveAttribute("aria-invalid", "true");
});

test("the user can type, and the page gets the new value", async () => {
    const user = userEvent.setup();
    const onChange = vi.fn();
    render(
        <Input
            aria-label="Name"
            onChange={(event) => onChange(event.target.value)}
        />,
    );

    await user.type(screen.getByRole("textbox"), "Asha");

    expect(screen.getByRole("textbox")).toHaveValue("Asha");
    expect(onChange).toHaveBeenLastCalledWith("Asha");
});

test("a disabled field cannot be changed", async () => {
    const user = userEvent.setup();
    render(<EmailField disabled />);
    const input = screen.getByRole("textbox", { name: "Email" });

    await user.type(input, "asha@example.com");

    expect(input).toBeDisabled();
    expect(input).toHaveValue("");
});
