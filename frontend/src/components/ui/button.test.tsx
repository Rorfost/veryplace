import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test, vi } from "vitest";
import { Button } from "./button";

test("the default size has the height that fits a finger or a mouse", () => {
    render(<Button>Save</Button>);

    expect(screen.getByRole("button")).toHaveClass("h-button");
});

test("it does not send a form unless it is asked to", () => {
    render(
        <>
            <Button>Cancel</Button>
            <Button type="submit">Save</Button>
        </>,
    );

    expect(screen.getByRole("button", { name: "Cancel" })).toHaveAttribute(
        "type",
        "button",
    );
    expect(screen.getByRole("button", { name: "Save" })).toHaveAttribute(
        "type",
        "submit",
    );
});

test("a loading button stops more clicks and keeps the focus", async () => {
    const user = userEvent.setup();
    const onClick = vi.fn();
    const { rerender } = render(<Button onClick={onClick}>Save</Button>);
    await user.tab();

    rerender(
        <Button loading onClick={onClick}>
            Saving
        </Button>,
    );
    const button = screen.getByRole("button", { name: "Saving" });
    await user.click(button);
    await user.keyboard("{Enter}");

    expect(button).toHaveFocus();
    expect(button).toHaveAttribute("aria-busy", "true");
    expect(button).toHaveAttribute("aria-disabled", "true");
    expect(button.querySelector("[data-slot=spinner]")).toBeInTheDocument();
    expect(onClick).not.toHaveBeenCalled();
});
