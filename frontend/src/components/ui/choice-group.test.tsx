import { useState } from "react";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test } from "vitest";
import { ChoiceGroup } from "./choice-group";
import { Field, FieldLabel } from "./field";

const options = [
    { value: "text", label: "Text" },
    { value: "code", label: "Code", description: "Every line stays." },
] as const;

function Example() {
    const [value, setValue] = useState<"text" | "code">("text");

    return (
        <Field>
            <FieldLabel>Format</FieldLabel>
            <ChoiceGroup
                options={options}
                value={value}
                onValueChange={setValue}
            />
        </Field>
    );
}

test("has a name for the group and for each choice", async () => {
    render(<Example />);
    const user = userEvent.setup();

    expect(screen.getByRole("radiogroup", { name: "Format" })).toBeVisible();
    expect(screen.getByRole("radio", { name: "Text" })).toBeChecked();

    await user.click(screen.getByRole("radio", { name: "Code" }));
    expect(screen.getByRole("radio", { name: "Code" })).toBeChecked();
});

test("connects a description with its choice", () => {
    render(<Example />);

    expect(
        screen.getByRole("radio", { name: "Code" }),
    ).toHaveAccessibleDescription("Every line stays.");
    expect(
        screen.getByRole("radio", { name: "Text" }),
    ).not.toHaveAccessibleDescription();
});
