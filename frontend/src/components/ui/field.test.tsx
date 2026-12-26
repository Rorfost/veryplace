import { render, screen } from "@testing-library/react";
import { expect, test } from "vitest";
import { Field, FieldDescription, FieldError, FieldLabel } from "./field";
import { Input } from "./input";

function EmailField({ error }: { error?: string }) {
    return (
        <Field invalid={Boolean(error)}>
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
