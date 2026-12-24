import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test, vi } from "vitest";
import { Button } from "./button";

const variants = [
    ["default", "bg-primary"],
    ["secondary", "bg-secondary"],
    ["outline", "border-input"],
    ["ghost", "text-foreground"],
    ["destructive", "bg-destructive"],
    ["link", "text-link"],
] as const;

test.each(variants)("the %s variant has its own look", (variant, className) => {
    render(<Button variant={variant}>Save</Button>);

    expect(screen.getByRole("button", { name: "Save" })).toHaveClass(className);
});

test("the default size is 44 px high, so it is easy to touch", () => {
    render(<Button>Save</Button>);

    expect(screen.getByRole("button")).toHaveClass("h-11");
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

test("it works with the mouse and the keyboard", async () => {
    const user = userEvent.setup();
    const onClick = vi.fn();
    render(<Button onClick={onClick}>Save</Button>);

    await user.click(screen.getByRole("button"));
    await user.keyboard("{Enter}");
    await user.keyboard(" ");

    expect(onClick).toHaveBeenCalledTimes(3);
});

test("a disabled button does nothing", async () => {
    const user = userEvent.setup();
    const onClick = vi.fn();
    render(
        <Button disabled onClick={onClick}>
            Save
        </Button>,
    );

    await user.click(screen.getByRole("button"));

    expect(screen.getByRole("button")).toBeDisabled();
    expect(onClick).not.toHaveBeenCalled();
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
