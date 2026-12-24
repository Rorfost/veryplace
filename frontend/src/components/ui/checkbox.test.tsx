import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test, vi } from "vitest";
import { Checkbox } from "./checkbox";
import { Field, FieldLabel } from "./field";

test("a click on the text and the space key both change it", async () => {
    const user = userEvent.setup();
    const onChange = vi.fn();

    render(
        <Field>
            <FieldLabel>
                <Checkbox onCheckedChange={(checked) => onChange(checked)} />
                Keep me logged in
            </FieldLabel>
        </Field>,
    );

    const checkbox = screen.getByRole("checkbox", {
        name: "Keep me logged in",
    });

    await user.click(screen.getByText("Keep me logged in"));
    expect(checkbox).toBeChecked();

    checkbox.focus();
    await user.keyboard(" ");
    expect(checkbox).not.toBeChecked();
    expect(onChange.mock.calls).toEqual([[true], [false]]);
});
